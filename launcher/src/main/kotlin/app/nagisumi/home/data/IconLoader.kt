// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.nagisumi.launcher.core.AppKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads badged launcher icons off the main thread into a 300-entry in-memory LRU. */
class IconLoader(private val repository: AppRepository) {
    private val cache = LruCache<AppKey, ImageBitmap>(CACHE_SIZE)

    suspend fun load(key: AppKey): ImageBitmap? {
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val info = repository.activityInfo(key) ?: return@withContext null
            val drawable = info.getBadgedIcon(0)
            val width = drawable.intrinsicWidth.coerceAtLeast(1)
            val height = drawable.intrinsicHeight.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, width, height)
            drawable.draw(Canvas(bitmap))
            bitmap.asImageBitmap().also { cache.put(key, it) }
        }
    }

    /** Drops cached icons after package changes so updated icons are re-read. */
    fun clear() = cache.evictAll()

    private companion object {
        const val CACHE_SIZE = 300
    }
}
