// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui

import app.nagisumi.home.ui.drawer.railAnchors
import app.nagisumi.home.ui.drawer.railDrag
import app.nagisumi.home.ui.drawer.railTap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerRailTest {
    @Test
    fun sampledTapsAndDragsAgreeAtGlyphCenters() {
        for (sectionCount in 2..70) {
            for (budget in 2..12) {
                val anchors = railAnchors(sectionCount, budget)
                assertEquals(0, anchors.first())
                assertEquals(sectionCount - 1, anchors.last())
                assertTrue(anchors.zipWithNext().all { (a, b) -> a < b })
                anchors.forEachIndexed { slot, section ->
                    val glyphCenter = (slot + 0.5f) / anchors.size
                    assertEquals(section, railTap(anchors, glyphCenter))
                    assertEquals(section, railDrag(anchors, sectionCount, glyphCenter))
                }
            }
        }
    }

    @Test
    fun everyHiddenSectionIsReachableByDraggingEvenWithOneVisibleGlyph() {
        for (budget in 1..6) {
            val anchors = railAnchors(59, budget)
            val visited = (0..1_000).map { railDrag(anchors, 59, it / 1_000f) }.toSet()
            assertEquals((0..58).toSet(), visited)
        }
    }

    @Test
    fun tapBoundsSingleGlyphAndEmptyIndexAreSafe() {
        assertEquals(0, railTap(railAnchors(3, 3), -1f))
        assertEquals(2, railTap(railAnchors(3, 3), 2f))
        assertEquals(10, railTap(railAnchors(11, 1), 0.5f))
        assertEquals(null, railTap(railAnchors(0, 0), 0.5f))
        assertEquals(null, railDrag(emptyList(), 0, 0.5f))
    }
}
