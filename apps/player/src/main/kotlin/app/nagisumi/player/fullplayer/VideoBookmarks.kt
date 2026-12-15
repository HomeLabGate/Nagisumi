// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player.fullplayer

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class VideoBookmark(val id: String, val name: String, val atMs: Long)

internal fun bookmarkSeekPosition(mark: VideoBookmark, durationMs: Long): Long? =
    mark.atMs.takeIf { it >= 0 && it < durationMs }

/** A live, local playback source. No URI or source path is persisted in the bookmark store. */
internal data class BookmarkSource(
    val origin: String,
    val size: Long,
    val modified: String,
    private val path: String? = null,
) {
    suspend fun key(context: Context): String? {
        if (capture(context, origin) != this) return null
        val input = if (path != null) File(path).inputStream()
            else context.contentResolver.openInputStream(Uri.parse(origin)) ?: return null
        val key = bookmarkKey(origin, input)
        return key.takeIf { capture(context, origin) == this }
    }

    companion object {
        fun capture(context: Context, target: String): BookmarkSource? = runCatching {
            val uri = Uri.parse(target)
            when (uri.scheme) {
                "file", null -> {
                    val file = File(uri.path ?: return null).canonicalFile
                    if (!file.isAbsolute || file.path.split('/').any {
                            it in setOf("cache", "code_cache", "tmp")
                        }) return null
                    val stamp = Files.readAttributes(file.toPath(), BasicFileAttributes::class.java)
                    if (!stamp.isRegularFile || stamp.size() <= 0L || !file.canRead()) return null
                    BookmarkSource(
                        Uri.fromFile(file).toString(), stamp.size(),
                        stamp.lastModifiedTime().toString() + ":" + stamp.fileKey(),
                        file.path,
                    )
                }
                "content" -> {
                    // Only Android's local external-storage provider and durable read grants.
                    if (uri.authority != "com.android.externalstorage.documents" ||
                        !DocumentsContract.isDocumentUri(context, uri)) return null
                    val treeId = if (DocumentsContract.isTreeUri(uri))
                        DocumentsContract.getTreeDocumentId(uri) else null
                    val resolver = context.contentResolver
                    if (resolver.persistedUriPermissions.none { permission ->
                            permission.isReadPermission && (permission.uri == uri ||
                                (treeId != null && permission.uri.authority == uri.authority &&
                                    DocumentsContract.isTreeUri(permission.uri) &&
                                    DocumentsContract.getTreeDocumentId(permission.uri) == treeId))
                        }) return null
                    val cols = arrayOf(
                        DocumentsContract.Document.COLUMN_SIZE,
                        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                    )
                    resolver.query(uri, cols, null, null, null)?.use { cursor ->
                        if (!cursor.moveToFirst() || cursor.isNull(0) || cursor.isNull(1))
                            return null
                        val size = cursor.getLong(0)
                        val modified = cursor.getLong(1)
                        if (size <= 0 || modified <= 0) return null
                        BookmarkSource(uri.toString(), size, modified.toString())
                    }
                }
                else -> null
            }
        }.getOrNull()
    }
}

internal suspend fun bookmarkKey(origin: String, bytes: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(origin.toByteArray(Charsets.UTF_8))
    digest.update(0.toByte())
    bytes.use { input ->
        val buffer = ByteArray(256 * 1024)
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

internal class VideoBookmarkStore(context: Context) {
    private val prefs = context.getSharedPreferences("video_bookmarks", Context.MODE_PRIVATE)

    fun read(key: String): List<VideoBookmark> {
        val array = runCatching { JSONArray(prefs.getString(key, "[]")) }.getOrElse {
            throw java.io.IOException("Cannot read saved bookmarks")
        }
        return (0 until array.length()).mapNotNull { index ->
            val row = array.optJSONObject(index) ?: return@mapNotNull null
            val ms = row.optLong("atMs", -1)
            val id = row.optString("id")
            val name = row.optString("name")
            if (id.isBlank() || name.isBlank() || ms < 0) null else VideoBookmark(id, name, ms)
        }.sortedBy { it.atMs }
    }

    @Synchronized fun change(
        key: String,
        id: String?,
        name: String?,
        atMs: Long?,
    ): List<VideoBookmark> {
        val current = read(key)
        val next = if (id != null) {
            current.mapNotNull { mark ->
                if (mark.id != id) mark else name?.let { mark.copy(name = it) }
            }
        } else {
            check(atMs != null && name != null && current.size < 100)
            current + VideoBookmark(UUID.randomUUID().toString(), name, atMs)
        }.sortedBy { it.atMs }
        val array = JSONArray()
        next.forEach {
            array.put(JSONObject().put("id", it.id).put("name", it.name).put("atMs", it.atMs))
        }
        val edit = prefs.edit()
        if (next.isEmpty()) edit.remove(key) else edit.putString(key, array.toString())
        if (!edit.commit()) throw java.io.IOException("Cannot save bookmarks")
        return next
    }
}

internal suspend fun <T> bookmarkIo(operation: suspend () -> T): T? = try {
    operation()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}
