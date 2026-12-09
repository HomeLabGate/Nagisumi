// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core.icons

import java.io.StringReader
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** One activity an icon pack can theme; [activityName] is always fully qualified. */
data class IconComponent(
    val packageName: String,
    val activityName: String,
) {
    companion object {
        /**
         * Parses the appfilter component spellings packs actually ship:
         * `ComponentInfo{pkg/activity}`, `pkg/activity` and `pkg/.Activity`.
         * Returns null for anything else instead of failing the whole pack.
         */
        fun parse(raw: String?): IconComponent? {
            val text = raw?.trim().orEmpty()
            val inner = when {
                text.startsWith("ComponentInfo{") && text.endsWith("}") ->
                    text.removePrefix("ComponentInfo{").removeSuffix("}")
                else -> text
            }
            val slash = inner.indexOf('/')
            if (slash <= 0 || slash == inner.lastIndex) return null
            val pkg = inner.substring(0, slash).trim()
            var activity = inner.substring(slash + 1).trim()
            if (pkg.isEmpty() || activity.isEmpty()) return null
            if (activity.startsWith(".")) activity = pkg + activity
            return IconComponent(pkg, activity)
        }

        /** Builds a component from launcher-side names, expanding a relative activity. */
        fun of(packageName: String, activityName: String): IconComponent {
            val activity = if (activityName.startsWith(".")) {
                packageName + activityName
            } else {
                activityName
            }
            return IconComponent(packageName, activity)
        }
    }
}

/**
 * Parsed `appfilter.xml`: explicit component icons plus the fallback layers
 * (iconback/iconmask/iconupon) and scale for apps the pack does not theme.
 */
data class IconPackMap(
    val items: Map<IconComponent, String> = emptyMap(),
    val iconBack: String? = null,
    val iconMask: String? = null,
    val iconUpon: String? = null,
    /** Fallback icon scale from `<scale factor="…"/>`; 1 when the pack omits it. */
    val scale: Float = 1f,
) {
    /** Drawable name for one activity, or null when the pack has no explicit icon. */
    fun drawableFor(packageName: String, activityName: String): String? =
        items[IconComponent.of(packageName, activityName)]
}

/**
 * Reads ADW/Nova `appfilter.xml` through XmlPullParserFactory so the same code
 * runs in JVM tests (kxml2, test-only) and on device (the framework parser;
 * bundling kxml2 would shadow the framework's org.xmlpull classes and break
 * R8, task 098). Real packs are messy, so malformed entries are skipped and a
 * broken document yields whatever was collected before the error.
 */
object AppFilterParser {
    fun parse(xmlText: String): IconPackMap {
        if (xmlText.isBlank()) return IconPackMap()
        return runCatching {
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(xmlText))
            parse(parser)
        }.getOrDefault(IconPackMap())
    }

    /** Parses an already-opened parser, e.g. a compiled `res/xml/appfilter`. */
    fun parse(parser: XmlPullParser): IconPackMap {
        val items = LinkedHashMap<IconComponent, String>()
        var iconBack: String? = null
        var iconMask: String? = null
        var iconUpon: String? = null
        var scale = 1f
        runCatching {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name?.lowercase()) {
                        "item" -> {
                            val component = IconComponent.parse(parser.attr("component"))
                            val drawable = parser.attr("drawable")?.takeIf { it.isNotBlank() }
                            // First mapping wins: packs sometimes repeat a component
                            // with a generic fallback later in the file.
                            if (component != null && drawable != null) {
                                items.putIfAbsent(component, drawable)
                            }
                        }
                        "iconback" -> if (iconBack == null) iconBack = parser.layerName()
                        "iconmask" -> if (iconMask == null) iconMask = parser.layerName()
                        "iconupon" -> if (iconUpon == null) iconUpon = parser.layerName()
                        "scale", "iconscale" -> {
                            val factor = (parser.attr("factor") ?: parser.attr("value"))
                                ?.toFloatOrNull()
                            if (factor != null && factor > 0f) scale = factor
                        }
                    }
                }
                event = parser.next()
            }
        }
        return IconPackMap(items, iconBack, iconMask, iconUpon, scale)
    }

    private fun XmlPullParser.attr(name: String): String? =
        getAttributeValue(null, name)?.trim()

    /** Fallback layers are spelled `img1="name"` (ADW) or `drawable="name"`. */
    private fun XmlPullParser.layerName(): String? =
        (attr("img1") ?: attr("drawable") ?: attr("name"))?.takeIf { it.isNotBlank() }
}
