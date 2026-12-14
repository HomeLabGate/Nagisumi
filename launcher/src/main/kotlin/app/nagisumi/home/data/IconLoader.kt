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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/** Renders sized icons off the main thread and caches them within a byte budget. */
class IconLoader(
    context: Context,
    private val repository: AppRepository,
    private val iconPacks: IconPackRepository,
    private val settings: StateFlow<LauncherSettings>,
) {
    private val appContext = context.applicationContext
    private val decoding = Dispatchers.IO.limitedParallelism(3)
    private val cache = object : LruCache<CacheKey, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: CacheKey, value: Bitmap): Int = value.allocationByteCount
    }

    internal data class Revision(
        val app: Long,
        val style: IconStyle,
        val pack: String?,
        val packRevision: Long,
    )

    private data class CacheKey(val key: AppKey, val revision: Revision)

    private fun revision(
        key: AppKey,
        versions: PackageVersions,
        current: LauncherSettings,
    ): Revision {
        val pack = current.iconPackPackage.takeIf { current.iconStyle == IconStyle.PACK }
        return Revision(
            app = versions.revision(key.profilePackage),
            style = current.iconStyle,
            pack = pack,
            packRevision = pack?.let { versions.revision(ProfilePackage(it, repository.ownUserId)) }
                ?: 0,
        )
    }

    internal fun currentRevision(key: AppKey): Revision =
        revision(key, repository.packages.value, settings.value)

    internal fun revisions(key: AppKey): Flow<Revision> =
        combine(repository.packages, settings) { versions, current ->
            revision(key, versions, current)
        }.distinctUntilChanged()

    internal suspend fun load(key: AppKey, expected: Revision): ImageBitmap? {
        val cacheKey = CacheKey(key, expected)
        if (currentRevision(key) != expected) return null
        cache.get(cacheKey)?.let { return it.asImageBitmap() }
        return withContext(decoding) {
            if (currentRevision(key) != expected) return@withContext null
            val info = repository.activityInfo(key) ?: return@withContext null
            // Themed/pack icons are composited unbadged, so restore the profile badge.
            val bitmap = runCatching {
                val styled = when (expected.style) {
                    IconStyle.SYSTEM -> null
                    IconStyle.THEMED -> themed(info.getIcon(0))
                    IconStyle.PACK -> packed(key, info.getIcon(0), expected)
                }
                styled?.let { badged(info.user, it) } ?: render(info.getBadgedIcon(0))
            }.getOrNull() ?: return@withContext null
            // A superseded decode must not publish an icon, including on pack/style changes.
            if (currentRevision(key) != expected) return@withContext null
            cache.put(cacheKey, bitmap)
            bitmap.asImageBitmap().takeIf { currentRevision(key) == expected }
        }
    }

    /**
     * Warms the cache for the first drawer screens (task 100) so opening the
     * drawer does not decode icons during the open animation. Sequential on
     * purpose: [load] already hops to IO and cache hits return at once.
     */
    suspend fun prefetch(keys: List<AppKey>) {
        for (key in keys) load(key, currentRevision(key))
    }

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
    private fun packed(key: AppKey, systemIcon: Drawable, expected: Revision): Bitmap? {
        val packPackage = expected.pack ?: return null
        val pack = iconPacks.load(packPackage, expected.packRevision) ?: return null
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
            val maskLayer = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
            drawFull(mask, Canvas(maskLayer))
            iconCanvas.drawBitmap(maskLayer, 0f, 0f, paint)
        }
        canvas.drawBitmap(iconLayer, 0f, 0f, null)
        upon?.let { drawFull(it, canvas) }
        return bitmap
    }

    /** Adds the work-profile badge the badged system icon would have carried. */
    private fun badged(user: android.os.UserHandle, bitmap: Bitmap): Bitmap {
        if (user == Process.myUserHandle()) return bitmap
        val drawable = BitmapDrawable(appContext.resources, bitmap)
        return render(appContext.packageManager.getUserBadgedIcon(drawable, user))
    }

    private fun drawFull(drawable: Drawable, canvas: Canvas) {
        drawable.setBounds(0, 0, SIZE, SIZE)
        drawable.draw(canvas)
    }

    private fun render(drawable: Drawable): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val width = drawable.intrinsicWidth.coerceAtLeast(1)
        val height = drawable.intrinsicHeight.coerceAtLeast(1)
        val scale = SIZE.toFloat() / maxOf(width, height)
        val w = (width * scale).toInt().coerceIn(1, SIZE)
        val h = (height * scale).toInt().coerceIn(1, SIZE)
        val left = (SIZE - w) / 2
        val top = (SIZE - h) / 2
        drawable.bounds = Rect(left, top, left + w, top + h)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    private companion object {
        const val CACHE_BYTES = 24 * 1024 * 1024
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
