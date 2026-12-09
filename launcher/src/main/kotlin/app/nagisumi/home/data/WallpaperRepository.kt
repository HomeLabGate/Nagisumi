// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.app.WallpaperManager
import android.content.Context
import android.net.Uri
import java.io.InputStream

/** Where a wallpaper in the picker comes from. */
enum class WallpaperSource { BUNDLED, PACK }

/** One pickable wallpaper; [id] is the asset/provider key, [name] the label. */
data class WallpaperChoice(
    val id: String,
    val name: String,
    val source: WallpaperSource,
)

/** Which screens a wallpaper applies to. */
enum class WallpaperTarget(val flags: Int) {
    HOME(WallpaperManager.FLAG_SYSTEM),
    LOCK(WallpaperManager.FLAG_LOCK),
    BOTH(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
}

/**
 * Wallpapers for the home long-press picker (task 096): three bundled in the
 * launcher, plus the wallpaper pack app's collection when installed.
 *
 * Pack contract (implemented by task 097, `app.nagisumi.wallpapers`): an
 * exported provider at [PACK_AUTHORITY], read permission SUITE, where
 * `content://<authority>/wallpapers` queries to `id`/`name` rows and
 * `.../wallpapers/<id>` / `.../thumbnails/<id>` open the WebP streams.
 */
object WallpaperRepository {

    const val PACK_AUTHORITY = "app.nagisumi.wallpapers.provider"

    // Computed, not stored: Uri.parse is an Android stub in unit tests.
    private val packBase: Uri get() = Uri.parse("content://$PACK_AUTHORITY")

    /** Bundled under `assets/wallpapers/` (+ `thumbnails/`), from the Modern pack. */
    val bundled: List<WallpaperChoice> = listOf(
        WallpaperChoice("stillwater", "Stillwater", WallpaperSource.BUNDLED),
        WallpaperChoice("orbital-arcs", "Orbital Arcs", WallpaperSource.BUNDLED),
        WallpaperChoice("liquid-glass-ribbon", "Liquid Glass Ribbon", WallpaperSource.BUNDLED),
    )

    /** Pack wallpapers, or empty when the pack app is not installed. */
    fun packChoices(context: Context): List<WallpaperChoice> = runCatching {
        val uri = packBase.buildUpon().appendPath("wallpapers").build()
        context.contentResolver.query(uri, arrayOf("id", "name"), null, null, null)?.use { cursor ->
            val idColumn = cursor.getColumnIndex("id")
            val nameColumn = cursor.getColumnIndex("name")
            if (idColumn < 0) return@use emptyList()
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getString(idColumn) ?: continue
                    val name = if (nameColumn >= 0) cursor.getString(nameColumn) else null
                    add(WallpaperChoice(id, name ?: id, WallpaperSource.PACK))
                }
            }
        } ?: emptyList()
    }.getOrDefault(emptyList())

    fun openThumbnail(context: Context, choice: WallpaperChoice): InputStream? =
        open(context, choice, thumbnail = true)

    fun openWallpaper(context: Context, choice: WallpaperChoice): InputStream? =
        open(context, choice, thumbnail = false)

    private fun open(context: Context, choice: WallpaperChoice, thumbnail: Boolean): InputStream? =
        runCatching {
            when (choice.source) {
                WallpaperSource.BUNDLED -> {
                    val dir = if (thumbnail) "wallpapers/thumbnails" else "wallpapers"
                    context.assets.open("$dir/${choice.id}.webp")
                }
                WallpaperSource.PACK -> {
                    val kind = if (thumbnail) "thumbnails" else "wallpapers"
                    val uri = packBase.buildUpon()
                        .appendPath(kind)
                        .appendPath(choice.id)
                        .build()
                    context.contentResolver.openInputStream(uri)
                }
            }
        }.getOrNull()

    /** Applies [choice] to [target]; false when the stream or the manager fails. */
    fun apply(context: Context, choice: WallpaperChoice, target: WallpaperTarget): Boolean =
        runCatching {
            val stream = openWallpaper(context, choice) ?: return false
            stream.use {
                WallpaperManager.getInstance(context)
                    .setStream(it, null, true, target.flags)
            }
            true
        }.getOrDefault(false)
}
