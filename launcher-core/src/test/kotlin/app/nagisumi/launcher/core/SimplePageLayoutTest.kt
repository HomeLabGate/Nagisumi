// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimplePageLayoutTest {
    private val apps = List(150) { AppKey("test.example.app${it / 2}", "Main", (it % 2).toLong()) }

    @Test
    fun eachVisibleProfileKeyIsReachableExactlyOnce() {
        for ((total, pages) in listOf(0 to 1, 1 to 1, 20 to 1, 21 to 2, 150 to 8)) {
            val visible = apps.take(total)
            val layout = SimplePageLayout(visible, 20)
            assertEquals(pages, layout.pageCount)
            assertEquals(visible, (0 until pages).flatMap(layout::keysOn))
        }
    }

    @Test
    fun reflowKeepsAnchorAndRemovingTheLastTileClampsThePage() {
        val anchor = apps[40]
        val old = SimplePageLayout(apps, 20)
        val rotated = SimplePageLayout(apps, 12)
        assertEquals(2, old.pageFor(anchor, 2))
        assertEquals(3, rotated.pageFor(anchor, 2))
        assertTrue(anchor in rotated.keysOn(3))

        val withoutLast = SimplePageLayout(apps.take(20), 20)
        assertEquals(0, withoutLast.pageFor(apps[20], 1))
        assertTrue(withoutLast.keysOn(1).isEmpty())
    }
}
