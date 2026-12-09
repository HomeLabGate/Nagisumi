// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.IconStyle
import app.nagisumi.launcher.core.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Loads launcher icons off the main thread into a 300-entry in-memory LRU,
 * applying the icon style from Settings → Look: system icons as shipped,
 * monochrome themed icons (white on #151517), or an installed icon pack
 * (explicit pack icon, else the pack's iconback/mask/upon fallback layers
 * over the system icon). The cache key carries the style, so changing it
 * never serves a stale icon; [version] lets composed icons reload at once.
 */
class IconLoader(
    context: Context,
    private val repository: AppRepository,
    private val iconPacks: IconPackRepository,
    private val settings: StateFlow<LauncherSettings>,
) {
    private val appContext = context.applicationContext
    private val cache = LruCache<CacheKey, ImageBitmap>(CACHE_SIZE)
    private val _version = MutableStateFlow(0)

    /** Bumped when the icon style changes, so visible icons re-load. */
    val version: StateFlow<Int> = _version.asStateFlow()

    private data class CacheKey(val key: AppKey, val style: IconStyle, val pack: String?)

    suspend fun load(key: AppKey): ImageBitmap? {
        val current = settings.value
        val cacheKey = CacheKey(key, current.iconStyle, current.iconPackPackage)
        cache.get(cacheKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            val info = repository.activityInfo(key) ?: return@withContext null
            // Themed/pack icons are composited unbadged, so the work-profile
            // badge is added back; the system path already carries it.
            val styled = when (current.iconStyle) {
                IconStyle.SYSTEM -> null
                IconStyle.THEMED -> themed(info.getIcon(0))
                IconStyle.PACK -> packed(key, info.getIcon(0))
            }
            val bitmap = styled?.let { badged(key, it) } ?: render(info.getBadgedIcon(0))
            bitmap.asImageBitmap().also { cache.put(cacheKey, it) }
        }
    }

    /**
     * Warms the cache for the first drawer screens (task 100) so opening the
     * drawer does not decode icons during the open animation. Sequential on
     * purpose: [load] already hops to IO and cache hits return at once.
     */
    suspend fun prefetch(keys: List<AppKey>) {
        for (key in keys) load(key)
    }

    /** Drops cached icons and reloads visible ones after a style change. */
    fun invalidate() {
        cache.evictAll()
        _version.value += 1
    }

    /** Drops cached icons after package changes so updated icons are re-read. */
    fun clear() = cache.evictAll()

    /** Monochrome layer tinted white on the #151517 surface, or null if none. */
    private fun themed(icon: Drawable): Bitmap? {
        val mono = (icon as? AdaptiveIconDrawable)?.monochrome ?: return null
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(NgColors.SurfaceHigh.toArgb())
        // The monochrome layer is drawn for the adaptive safe zone; inset it
        // the way the system does so the glyph does not touch the edges.
        val inset = (SIZE * MONO_INSET).toInt()
        mono.mutate().apply {
            setTint(Color.WHITE)
            setBounds(inset, inset, SIZE - inset, SIZE - inset)
            draw(canvas)
        }
        return bitmap
    }

    /** Pack icon for [key], or the fallback layers over the system icon. */
    private fun packed(key: AppKey, systemIcon: Drawable): Bitmap? {
        val packPackage = settings.value.iconPackPackage ?: return null
        val pack = iconPacks.load(packPackage) ?: return null
        pack.iconFor(key.packageName, key.activityName)?.let { return render(it) }
        val back = pack.drawable(pack.map.iconBack)
        val mask = pack.drawable(pack.map.iconMask)
        val upon = pack.drawable(pack.map.iconUpon)
        if (back == null && mask == null && upon == null) return null
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        back?.let { drawFull(it, canvas) }
        // System icon scaled by the pack factor, clipped by its mask.
        val iconLayer = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val iconCanvas = Canvas(iconLayer)
        val scaled = (SIZE * pack.map.scale.coerceIn(0.1f, 1.5f)).toInt()
        val offset = (SIZE - scaled) / 2
        systemIcon.setBounds(offset, offset, offset + scaled, offset + scaled)
        systemIcon.draw(iconCanvas)
        if (mask != null) {
            val paint = Paint().apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            iconCanvas.drawBitmap(render(mask, SIZE), 0f, 0f, paint)
        }
        canvas.drawBitmap(iconLayer, 0f, 0f, null)
        upon?.let { drawFull(it, canvas) }
        return bitmap
    }

    /** Adds the work-profile badge the badged system icon would have carried. */
    private fun badged(key: AppKey, bitmap: Bitmap): Bitmap {
        val user = repository.userHandle(key) ?: return bitmap
        if (user == Process.myUserHandle()) return bitmap
        val drawable = BitmapDrawable(appContext.resources, bitmap)
        return render(appContext.packageManager.getUserBadgedIcon(drawable, user))
    }

    private fun drawFull(drawable: Drawable, canvas: Canvas) {
        drawable.setBounds(0, 0, SIZE, SIZE)
        drawable.draw(canvas)
    }

    private fun render(drawable: Drawable, size: Int = 0): Bitmap {
        val width = if (size > 0) size else drawable.intrinsicWidth.coerceAtLeast(1)
        val height = if (size > 0) size else drawable.intrinsicHeight.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawable.bounds = Rect(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    private companion object {
        const val CACHE_SIZE = 300

        /** Composited (themed/pack) icons render at this square size. */
        const val SIZE = 192
        const val MONO_INSET = 0.16f
    }
}

/** Icons to prefetch: the first [limit] visible drawer apps, hidden ones skipped. */
internal fun iconPrefetchKeys(
    apps: List<AppEntry>,
    hidden: Set<AppKey>,
    limit: Int = ICON_PREFETCH_LIMIT,
): List<AppKey> = apps.asSequence()
    .filter { it.key !in hidden }
    .take(limit)
    .map { it.key }
    .toList()

/** Roughly the first two drawer screens (4 columns x 6 rows x 2). */
internal const val ICON_PREFETCH_LIMIT = 48
