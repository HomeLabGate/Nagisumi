// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import android.content.Context
import org.json.JSONObject

/** One wallpaper in the pack; [id] is the asset/provider key. */
data class WallpaperEntry(val id: String, val name: String, val collection: String)

/** A named collection (Modern / Traditional) in `assets/wallpapers/index.json`. */
data class WallpaperCollection(val id: String, val name: String, val wallpapers: List<WallpaperEntry>)

/**
 * Catalog for the wallpaper pack (task 097). The artwork is the finished
 * Modern and Traditional collections from `design/wallpaper-packs/`, copied
 * as-is into `assets/wallpapers/` (+ `thumbnails/`); `index.json` there is
 * the source of truth for ids, names, and collection order.
 */
object WallpaperIndex {

    const val INDEX_ASSET = "wallpapers/index.json"

    private val idPattern = Regex("[a-z0-9]+(-[a-z0-9]+)*")

    /** Asset path for [id], or null when the id is not a safe catalog key. */
    fun assetPath(id: String, thumbnail: Boolean): String? {
        if (!idPattern.matches(id)) return null
        return if (thumbnail) "wallpapers/thumbnails/$id.webp" else "wallpapers/$id.webp"
    }

    fun parse(json: String): List<WallpaperCollection> {
        val collections = JSONObject(json).getJSONArray("collections")
        return buildList {
            for (i in 0 until collections.length()) {
                val collection = collections.getJSONObject(i)
                val collectionId = collection.getString("id")
                val wallpapers = collection.getJSONArray("wallpapers")
                val entries = buildList {
                    for (j in 0 until wallpapers.length()) {
                        val wallpaper = wallpapers.getJSONObject(j)
                        add(
                            WallpaperEntry(
                                id = wallpaper.getString("id"),
                                name = wallpaper.getString("name"),
                                collection = collectionId,
                            ),
                        )
                    }
                }
                add(WallpaperCollection(collectionId, collection.getString("name"), entries))
            }
        }
    }

    fun load(context: Context): List<WallpaperCollection> =
        context.assets.open(INDEX_ASSET).bufferedReader().use { parse(it.readText()) }

    fun entries(context: Context): List<WallpaperEntry> = load(context).flatMap { it.wallpapers }
}
