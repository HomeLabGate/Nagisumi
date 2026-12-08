// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.models

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

sealed class PackStatus {
    data object NotInstalled : PackStatus()
    data class Downloading(val doneBytes: Long, val totalBytes: Long) : PackStatus() {
        val fraction: Float get() = if (totalBytes <= 0) 0f else (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
    }
    data object Installed : PackStatus()
    data class Failed(val message: String) : PackStatus()
}

/**
 * Downloads, verifies and stores tinyasr packs in app-private storage
 * ([dir], normally filesDir/models/tinyasr/, see [inFilesDir]).
 * A pack is downloaded only when the user asks; the .gz is checked against its pinned SHA-256 before it is
 * unpacked, and a partial or failed download leaves nothing behind.
 */
class PackStore(
    private val dir: File,
    private val client: OkHttpClient = defaultClient(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val catalog: List<ModelPack> = ModelPacks.all,
    private val vad: VadModel = ModelPacks.vad,
    /** Where a model file is downloaded from. Tests point this at a local server. */
    private val urlFor: (String) -> String = ModelPacks::urlFor,
) {
    private val _status = MutableStateFlow(catalog.associate { it.id to initialStatus(it) })
    val status: StateFlow<Map<String, PackStatus>> = _status.asStateFlow()
    private val jobs = ConcurrentHashMap<String, Job>()
    private val downloader = VerifiedDownloader(client)

    fun packFile(pack: ModelPack) = File(dir, "${pack.id}.tzf")
    val vadFile: File get() = File(dir, "silero_vad.onnx")
    private fun marker(name: String) = File(dir, "$name.sha256")

    fun isInstalled(pack: ModelPack): Boolean = installed(packFile(pack), pack.sha256) && vadInstalled()
    private fun vadInstalled() = installed(vadFile, vad.sha256)
    private fun installed(file: File, sha: String) =
        file.isFile && marker(file.name).let { it.isFile && it.readText().trim() == sha }

    private fun initialStatus(pack: ModelPack): PackStatus =
        if (isInstalled(pack)) PackStatus.Installed else PackStatus.NotInstalled

    fun statusOf(id: String): PackStatus = _status.value[id] ?: PackStatus.NotInstalled

    /** Bytes the installed packs (and the VAD) use on the phone. */
    fun usedBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0L

    /** Starts downloading [pack] (and the VAD if missing). Does nothing if it is installed or already running. */
    fun download(pack: ModelPack): Job? {
        if (isInstalled(pack)) { set(pack.id, PackStatus.Installed); return null }
        jobs[pack.id]?.takeIf { it.isActive }?.let { return it }
        val job = scope.launch {
            try {
                install(pack)
                set(pack.id, PackStatus.Installed)
            } catch (e: kotlinx.coroutines.CancellationException) {
                set(pack.id, PackStatus.NotInstalled)
                throw e
            } catch (e: ChecksumMismatchException) {
                set(pack.id, PackStatus.Failed("The download was corrupted (checksum mismatch). Try again."))
            } catch (e: Exception) {
                set(pack.id, PackStatus.Failed(e.message ?: "Download failed."))
            } finally {
                jobs.remove(pack.id)
            }
        }
        jobs[pack.id] = job
        return job
    }

    fun cancel(pack: ModelPack) {
        jobs.remove(pack.id)?.cancel()
        set(pack.id, PackStatus.NotInstalled)
    }

    /** Deletes an installed pack. The VAD goes too once no pack is left. */
    fun delete(pack: ModelPack) {
        cancel(pack)
        packFile(pack).delete()
        marker(packFile(pack).name).delete()
        if (catalog.none { isInstalled(it) }) {
            vadFile.delete()
            marker(vadFile.name).delete()
        }
        set(pack.id, PackStatus.NotInstalled)
    }

    /** Downloads and installs synchronously (suspends). Visible for tests. */
    suspend fun install(pack: ModelPack) = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val total = pack.downloadBytes + if (vadInstalled()) 0 else vad.downloadBytes
        var done = 0L
        set(pack.id, PackStatus.Downloading(0, total))
        if (!vadInstalled()) {
            fetch(urlFor(VAD_FILE), vad.sha256, vadFile) { n -> done = n; set(pack.id, PackStatus.Downloading(done, total)) }
        }
        val base = done
        fetch(urlFor("${pack.id}.tzf.gz"), pack.sha256, packFile(pack)) { n -> set(pack.id, PackStatus.Downloading(base + n, total)) }
    }

    private suspend fun fetch(url: String, sha256: String, target: File, progress: (Long) -> Unit) {
        val part = File(dir, "${target.name}.gz")
        val unpacked = File(dir, "${target.name}.tmp")
        try {
            downloader.download(url, sha256, part, progress)
            currentCoroutineContext().ensureActive()
            GZIPInputStream(part.inputStream().buffered()).use { input ->
                unpacked.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                    }
                }
            }
            if (!unpacked.renameTo(target)) throw IOException("Could not store the pack")
            marker(target.name).writeText(sha256)
        } finally {
            part.delete()
            unpacked.delete()
        }
    }

    private fun set(id: String, status: PackStatus) = _status.update { it + (id to status) }

    companion object {
        const val VAD_FILE = "silero_vad.onnx.gz"

        /** The store under filesDir/models/tinyasr/, where packs live on the phone. */
        fun inFilesDir(filesDir: File): PackStore =
            PackStore(File(filesDir, "models/tinyasr"))

        fun defaultClient(): OkHttpClient = VerifiedDownloader.defaultClient()

        fun sha256Hex(bytes: ByteArray): String = VerifiedDownloader.sha256Hex(bytes)
    }
}
