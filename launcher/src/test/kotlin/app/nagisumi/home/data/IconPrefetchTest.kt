// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import org.junit.Assert.assertEquals
import org.junit.Test

class IconPrefetchTest {
    private fun entry(index: Int): AppEntry {
        val key = AppKey("com.example.app$index", "com.example.app$index.Main", 0)
        return AppEntry(key, "App $index", key.packageName, key.activityName, 0, false)
    }

    @Test
    fun `prefetch takes the first two drawer screens`() {
        val apps = (0 until 100).map(::entry)
        val keys = iconPrefetchKeys(apps, hidden = emptySet())
        assertEquals(ICON_PREFETCH_LIMIT, keys.size)
        assertEquals(apps.first().key, keys.first())
        assertEquals(apps[ICON_PREFETCH_LIMIT - 1].key, keys.last())
    }

    @Test
    fun `prefetch skips hidden apps and keeps drawer order`() {
        val apps = (0 until 5).map(::entry)
        val keys = iconPrefetchKeys(apps, hidden = setOf(apps[1].key, apps[3].key))
        assertEquals(listOf(apps[0].key, apps[2].key, apps[4].key), keys)
    }

    @Test
    fun `prefetch of an empty drawer is empty`() {
        assertEquals(emptyList<AppKey>(), iconPrefetchKeys(emptyList(), hidden = emptySet()))
    }
}
