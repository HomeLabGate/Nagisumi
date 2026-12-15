// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.nagisumi.core.media.data.db.MediaEntity
import java.io.IOException

internal fun galleryCanRead(context: Context, item: MediaEntity): Boolean {
    val uri = Uri.parse(item.uri)
    if (uri.scheme != "content") return false
    return try {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }
}

internal fun galleryShareIntent(items: List<MediaEntity>): Intent {
    require(items.isNotEmpty())
    val uris = items.map { Uri.parse(it.uri) }
    require(uris.all { it.scheme == "content" })
    val uniqueTypes = items.map { it.mime }.distinct()
    val mime = when {
        uniqueTypes.size == 1 -> uniqueTypes.first()
        uniqueTypes.all { it.startsWith("image/") } -> "image/*"
        uniqueTypes.all { it.startsWith("video/") } -> "video/*"
        else -> "*/*"
    }
    val share = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE)
    share.type = mime
    share.clipData = ClipData.newRawUri(null, uris.first()).apply {
        uris.drop(1).forEach { addItem(ClipData.Item(it)) }
    }
    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (uris.size == 1) share.putExtra(Intent.EXTRA_STREAM, uris.first())
    else share.putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
    return Intent.createChooser(share, null)
}

internal fun launchGalleryIntent(context: Context, intent: Intent): Boolean = try {
    context.startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}
