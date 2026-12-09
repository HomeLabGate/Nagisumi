// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.FileNotFoundException
import kotlin.concurrent.thread

/**
 * Serves the pack to the launcher picker (task 096 contract), read
 * permission SUITE: `content://app.nagisumi.wallpapers.provider/wallpapers`
 * queries to `id`/`name`/`collection` rows, and `.../wallpapers/<id>` /
 * `.../thumbnails/<id>` open the WebP streams.
 */
class WallpaperProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        if (uri.pathSegments != listOf("wallpapers")) return null
        val context = context ?: return null
        val cursor = MatrixCursor(arrayOf("id", "name", "collection"))
        for (entry in WallpaperIndex.entries(context)) {
            cursor.addRow(arrayOf(entry.id, entry.name, entry.collection))
        }
        return cursor
    }

    override fun getType(uri: Uri): String? = when {
        uri.pathSegments == listOf("wallpapers") -> "vnd.android.cursor.dir/vnd.nagisumi.wallpaper"
        isStreamUri(uri) -> "image/webp"
        else -> null
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val context = context ?: throw FileNotFoundException(uri.toString())
        val segments = uri.pathSegments
        val thumbnail = when (segments.firstOrNull()) {
            "wallpapers" -> false
            "thumbnails" -> true
            else -> throw FileNotFoundException(uri.toString())
        }
        if (segments.size != 2) throw FileNotFoundException(uri.toString())
        val id = segments[1]
        if (WallpaperIndex.entries(context).none { it.id == id }) {
            throw FileNotFoundException(uri.toString())
        }
        val path = WallpaperIndex.assetPath(id, thumbnail)
            ?: throw FileNotFoundException(uri.toString())
        // Pipe the asset out; assets may be compressed in the APK, so
        // openFd is not reliable here.
        val pipe = ParcelFileDescriptor.createPipe()
        thread(name = "wallpaper-provider") {
            runCatching {
                context.assets.open(path).use { input ->
                    ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }
        return pipe[0]
    }

    private fun isStreamUri(uri: Uri): Boolean {
        val segments = uri.pathSegments
        return segments.size == 2 && segments[0] in listOf("wallpapers", "thumbnails")
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
