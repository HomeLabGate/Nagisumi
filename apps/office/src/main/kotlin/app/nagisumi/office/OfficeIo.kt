// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import app.nagisumi.core.files.FileNode
import app.nagisumi.core.files.FileRepository
import app.nagisumi.core.files.Mime
import app.nagisumi.core.files.NodeKind
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Reading/saving documents for the office viewers, plus the Office tool's recent list. */
class OfficeIo(private val context: Context, private val files: FileRepository) {
    private val prefs = context.getSharedPreferences("office", Context.MODE_PRIVATE)
    private val _recent = MutableStateFlow(loadRecent())
    val recent: StateFlow<List<Recent>> = _recent

    data class Recent internal constructor(
        val uri: String, val name: String, val opened: Long,
        val format: OfficeFormat?,
        internal val location: OfficeLocation?,
    )

    /**
     * A seekable local copy (PdfRenderer and ZipFile need random access). Raw files are used in
     * place; everything else (SAF, MediaStore, other apps' content://, SFTP/SMB) is copied to
     * the cache.
     */
    suspend fun localFile(node: FileNode, maxBytes: Long = MAX_BYTES): File =
        withContext(Dispatchers.IO) {
            if (node.kind == NodeKind.RAW) {
                return@withContext File(node.id).also {
                    if (!it.canRead()) throw IOException("Can't read ${node.name}")
                }
            }
            val dir = File(context.cacheDir, "office").apply { mkdirs() }
            dir.listFiles()
                ?.filter { System.currentTimeMillis() - it.lastModified() > CACHE_MAX_AGE_MS }
                ?.forEach { it.delete() }
            // Separate simultaneous opens so a renderer never sees another copy in progress.
            val out = File.createTempFile("viewer-", ".document", dir)
            var complete = false
            try {
                val input = files.backend(node).openInput(node)
                    ?: throw IOException("Couldn't open ${node.name}")
                input.use { stream ->
                    out.outputStream().use { output ->
                        val buffer = ByteArray(COPY_BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            ensureActive()
                            val count = stream.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > maxBytes) {
                                throw IOException(
                                    "${node.name} is larger than ${maxBytes / 1_048_576} MB",
                                )
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                }
                complete = true
                out
            } finally {
                if (!complete) out.delete()
            }
        }

    suspend fun readText(node: FileNode, max: Int = MAX_TEXT_BYTES): String =
        withContext(Dispatchers.IO) {
            val bytes = (
                files.backend(node).openInput(node)
                    ?: throw IOException("Couldn't open ${node.name}")
                ).use { it.readNBytes(max + 1) }
            if (bytes.size > max) {
                throw IOException(
                    "${node.name} is too large to edit here (over ${max / 1_000_000} MB)",
                )
            }
            String(bytes, Charsets.UTF_8)
        }

    /** Overwrites [node]. False when read-only, so the UI can offer "Save as". */
    suspend fun writeText(node: FileNode, text: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val out = files.backend(node).openOutput(node) ?: return@runCatching false
            out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            true
        }.getOrDefault(false)
    }

    suspend fun writeTo(uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("Can't write the file")
            output.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            true
        }.getOrDefault(false)
    }

    /** A FileNode for a content:// or file:// URI from the picker or another app. */
    fun nodeFor(uri: Uri, mimeHint: String? = null, writable: Boolean = true): FileNode {
        if (uri.scheme == "file") return FileNode.raw(File(uri.path.orEmpty()))
        var name = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "document"
        val provider = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val mime = if (OfficeFormat.fromMime(mimeHint) != null) mimeHint else provider ?: mimeHint
        if (OfficeFormat.detect(name) == null) {
            OfficeFormat.fromMime(mime)?.let { name += "." + extensionFor(it) }
        }
        return FileNode(
            kind = NodeKind.MEDIA,
            id = uri.toString(),
            name = name,
            isDir = false,
            mime = mime ?: Mime.guess(name),
            canWrite = writable,
        )
    }

    @Synchronized
    fun remember(uri: Uri, name: String, format: OfficeFormat) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }.recoverCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val previous = _recent.value.firstOrNull { it.uri == uri.toString() && it.format == format }
        val entry = Recent(uri.toString(), name, System.currentTimeMillis(), format, previous?.location)
        val list = (listOf(entry) + _recent.value.filter { it.uri != uri.toString() })
            .take(MAX_RECENT)
        _recent.value = list
        saveRecent(list)
    }

    internal fun lastLocation(uri: Uri, format: OfficeFormat): OfficeLocation =
        recent.value.firstOrNull { it.uri == uri.toString() && it.format == format }?.location
            ?: OfficeLocation()

    @Synchronized
    internal fun saveLocation(uri: Uri, format: OfficeFormat, location: OfficeLocation) {
        val previous = _recent.value.firstOrNull { it.uri == uri.toString() && it.format == format }
            ?: return
        if (previous.location == location) return
        val list = _recent.value.map { if (it.uri == previous.uri) it.copy(location = location) else it }
        _recent.value = list
        saveRecent(list)
    }

    @Synchronized
    fun forget(uri: String) {
        val list = _recent.value.filter { it.uri != uri }
        _recent.value = list
        saveRecent(list)
    }

    private fun saveRecent(list: List<Recent>) {
        val json = JSONArray(
            list.map {
                JSONObject()
                    .put("u", it.uri)
                    .put("n", it.name)
                    .put("t", it.opened)
                    .put("kind", it.format?.name.orEmpty())
                    .put("loc", it.location?.let { position -> JSONObject()
                        .put("i", position.index).put("s", position.sheet.orEmpty())
                        .put("r", position.row).put("x", position.xDp) })
            },
        )
        prefs.edit().putString("recent", json.toString()).apply()
    }

    private fun loadRecent(): List<Recent> = runCatching {
        val array = JSONArray(prefs.getString("recent", "[]"))
        (0 until array.length()).map { index ->
            array.getJSONObject(index).let {
                val name = it.getString("n")
                val format = OfficeFormat.entries.firstOrNull { kind -> kind.name == it.optString("kind") }
                    ?: OfficeFormat.detect(name)
                val location = it.optJSONObject("loc")?.let { loc ->
                    OfficeLocation(
                        loc.optInt("i"), loc.optString("s").ifBlank { null },
                        loc.optInt("r"), loc.optInt("x").coerceIn(0, 500_000),
                    )
                }
                Recent(it.getString("u"), name, it.optLong("t"), format, location)
            }
        }
    }.getOrDefault(emptyList())

    companion object {
        const val MAX_BYTES = 512L * 1024 * 1024
        private const val MAX_TEXT_BYTES = 8_000_000
        private const val COPY_BUFFER_SIZE = 256 * 1024
        private const val CACHE_MAX_AGE_MS = 86_400_000L
        private const val MAX_RECENT = 12

        fun extensionFor(format: OfficeFormat) = when (format) {
            OfficeFormat.PDF -> "pdf"
            OfficeFormat.DOCX -> "docx"
            OfficeFormat.XLSX -> "xlsx"
            OfficeFormat.PPTX -> "pptx"
            OfficeFormat.CSV -> "csv"
            OfficeFormat.TSV -> "tsv"
            OfficeFormat.TEXT -> "txt"
        }
    }
}
