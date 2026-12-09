// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.app.WallpaperManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperRepositoryTest {

    @Test
    fun `targets map to wallpaper manager flags`() {
        assertEquals(WallpaperManager.FLAG_SYSTEM, WallpaperTarget.HOME.flags)
        assertEquals(WallpaperManager.FLAG_LOCK, WallpaperTarget.LOCK.flags)
        assertEquals(
            WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK,
            WallpaperTarget.BOTH.flags,
        )
    }

    @Test
    fun `three bundled wallpapers with unique ids`() {
        assertEquals(3, WallpaperRepository.bundled.size)
        assertEquals(3, WallpaperRepository.bundled.map { it.id }.toSet().size)
        assertTrue(WallpaperRepository.bundled.all { it.source == WallpaperSource.BUNDLED })
    }
}
