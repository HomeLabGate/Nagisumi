// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.TypedValue
import app.nagisumi.launcher.core.icons.AppFilterParser
import app.nagisumi.launcher.core.icons.IconPackMap
import java.util.Locale

/** One installed ADW/Nova-format icon pack, as shown in Settings. */
data class IconPackInfo(
    val packageName: String,
    val label: String,
)

/**
 * A pack whose `appfilter.xml` is parsed and whose drawables can be resolved
 * by name through the pack's own resources.
 */
class LoadedIconPack internal constructor(
    val info: IconPackInfo,
    val map: IconPackMap,
    private val packContext: Context,
) {
    /** Drawable for an appfilter name, or null when the pack lacks that resource. */
    fun drawable(name: String?): Drawable? {
        if (name.isNullOrBlank()) return null
        val id = packContext.resources.getIdentifier(name, "drawable", info.packageName)
        if (id == 0) return null
        return runCatching {
            val resources = packContext.resources
            val value = TypedValue().also { resources.getValue(id, it, true) }
            val path = value.string?.toString().orEmpty()
            if (path.endsWith(".xml", ignoreCase = true)) {
                packContext.getDrawable(id)
            } else {
                // Avoid expanding a large raster pack asset at its source size or density.
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                    inScaled = false
                }
                BitmapFactory.decodeResource(resources, id, options)
                val longest = maxOf(options.outWidth, options.outHeight)
                if (longest <= 0) return@runCatching null
                options.inSampleSize = iconRasterSampleSize(longest)
                options.inJustDecodeBounds = false
                val bitmap = BitmapFactory.decodeResource(resources, id, options)
                    ?: return@runCatching null
                BitmapDrawable(resources, bitmap)
            }
        }.getOrNull()
    }

    /** Explicit pack icon for one activity, or null to use the fallback layers. */
    fun iconFor(packageName: String, activityName: String): Drawable? =
        drawable(map.drawableFor(packageName, activityName))
}

/**
 * Finds installed icon packs and loads their mappings. Discovery uses the two
 * intents packs advertise: ADW's `org.adw.launcher.THEMES` and Nova's
 * `com.novalauncher.THEME`. Call off the main thread: parsing a big pack's
 * appfilter reads thousands of entries.
 */
class IconPackRepository(context: Context) {
    private val appContext = context.applicationContext
    private data class CachedPack(
        val packageName: String,
        val generation: Long,
        val value: LoadedIconPack?,
    )
    private var cache: CachedPack? = null
    private val lock = Any()

    /** Installed packs, deduplicated by package and sorted by label. */
    fun installedPacks(): List<IconPackInfo> {
        val pm = appContext.packageManager
        val found = LinkedHashMap<String, IconPackInfo>()
        for (action in PACK_ACTIONS) {
            val resolved = runCatching {
                pm.queryIntentActivities(Intent(action), PackageManager.MATCH_ALL)
            }.getOrDefault(emptyList())
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == appContext.packageName) continue
                found.putIfAbsent(
                    pkg,
                    IconPackInfo(pkg, info.loadLabel(pm).toString().ifBlank { pkg }),
                )
            }
        }
        return found.values.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    /**
     * Parses one pack's appfilter from `res/xml/appfilter` or, failing that,
     * `assets/appfilter.xml`. Null when the package is gone or has neither.
     */
    internal fun load(packageName: String, generation: Long): LoadedIconPack? = synchronized(lock) {
        val previous = cache
        if (previous?.packageName == packageName && previous.generation == generation) {
            previous.value
        } else {
            loadUncached(packageName).also { cache = CachedPack(packageName, generation, it) }
        }
    }

    private fun loadUncached(packageName: String): LoadedIconPack? {
        val packContext = runCatching {
            appContext.createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
        }.getOrNull() ?: return null
        val map = readAppFilter(packContext, packageName) ?: return null
        val label = runCatching {
            val pm = appContext.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        }.getOrDefault(packageName)
        return LoadedIconPack(IconPackInfo(packageName, label), map, packContext)
    }

    private fun readAppFilter(packContext: Context, packageName: String): IconPackMap? {
        val resources = packContext.resources
        val xmlId = resources.getIdentifier("appfilter", "xml", packageName)
        if (xmlId != 0) {
            val parsed = runCatching {
                val xml = resources.getXml(xmlId)
                try {
                    AppFilterParser.parse(xml)
                } finally {
                    xml.close()
                }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return runCatching {
            packContext.assets.open("appfilter.xml").bufferedReader().use {
                AppFilterParser.parse(it.readText())
            }
        }.getOrNull()
    }

    private companion object {
        val PACK_ACTIONS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")
    }
}

/** Power-of-two decode sampling capped at 512 pixels before density-independent rendering. */
internal fun iconRasterSampleSize(longest: Int): Int {
    var sample = 1
    while ((longest.toLong() + sample - 1) / sample > 512L) sample *= 2
    return sample
}
