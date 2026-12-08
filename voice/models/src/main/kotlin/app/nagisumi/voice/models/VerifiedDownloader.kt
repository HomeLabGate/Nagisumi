// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.models

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Raised when a download does not match its pinned SHA-256. */
class ChecksumMismatchException(val expected: String, val actual: String) :
    IOException("Checksum mismatch: expected $expected, got $actual")

/**
 * Generic verified file downloader, shared by the tinyasr pack store and the
 * Phase 6 LLM models. Streams to a temp file next to [target], computes the
 * SHA-256 while copying, and renames onto [target] only on success, so a
 * partial or failed download leaves nothing behind. Resuming is not supported.
 */
class VerifiedDownloader(private val client: OkHttpClient = defaultClient()) {

    /**
     * Downloads [url] to [target], reporting copied bytes through [onProgress].
     * When [sha256] is non-null the download must match it or this throws
     * [ChecksumMismatchException]. A null [sha256] skips the check (for models
     * whose hash is not known yet; the caller must warn the user). Returns the
     * computed SHA-256 of the downloaded file, lowercase hex.
     */
    suspend fun download(
        url: String,
        sha256: String?,
        target: File,
        onProgress: (Long) -> Unit = {},
    ): String {
        target.parentFile?.mkdirs()
        val part = File(target.parentFile, "${target.name}.part")
        try {
            val request = Request.Builder().url(url).build()
            val actual = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Download failed: HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Download failed: empty response")
                part.outputStream().use { out -> copyHashing(body.byteStream(), out, onProgress) }
            }
            if (sha256 != null && !actual.equals(sha256, ignoreCase = true)) {
                throw ChecksumMismatchException(sha256, actual)
            }
            currentCoroutineContext().ensureActive()
            if (!part.renameTo(target)) throw IOException("Could not store the download")
            return actual
        } finally {
            part.delete()
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()

        /** Copies [input] to [out] and returns the SHA-256 of what was copied, as lowercase hex. */
        suspend fun copyHashing(
            input: InputStream,
            out: OutputStream,
            progress: (Long) -> Unit = {},
        ): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(64 * 1024)
            var total = 0L
            var lastReport = 0L
            while (true) {
                currentCoroutineContext().ensureActive()
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
                out.write(buf, 0, n)
                total += n
                if (total - lastReport >= 256 * 1024) {
                    progress(total)
                    lastReport = total
                }
            }
            progress(total)
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
    }
}
