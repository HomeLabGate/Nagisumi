// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WallpaperIndexTest {

    @Test
    fun assetPathBuildsWallpaperAndThumbnailPaths() {
        assertEquals("wallpapers/stillwater.webp", WallpaperIndex.assetPath("stillwater", false))
        assertEquals(
            "wallpapers/thumbnails/enso-and-reflection.webp",
            WallpaperIndex.assetPath("enso-and-reflection", true),
        )
    }

    @Test
    fun assetPathRejectsUnsafeIds() {
        assertNull(WallpaperIndex.assetPath("../index", false))
        assertNull(WallpaperIndex.assetPath("a/b", false))
        assertNull(WallpaperIndex.assetPath("", false))
        assertNull(WallpaperIndex.assetPath("Stillwater", false))
        assertNull(WallpaperIndex.assetPath("-stillwater", false))
    }
}
