// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherSettingsEditsTest {
    private val a = AppKey("com.example.a", "A", 0)
    private val b = AppKey("com.example.b", "B", 0)

    @Test
    fun hidingRemovesFromDock() {
        val s = LauncherSettings().withDockAdd(a).withHidden(a, true)
        assertTrue(a in s.hidden)
        assertFalse(a in s.dock)
        assertFalse(a in s.withHidden(a, false).hidden)
    }

    @Test
    fun renameTrimsAndBlankResets() {
        val s = LauncherSettings().withRename(a, "  Alpha ")
        assertEquals("Alpha", s.renamed[a])
        assertTrue(s.withRename(a, "  ").renamed.isEmpty())
    }

    @Test
    fun dockAddFillsFirstFreeSlotOnce() {
        val s = LauncherSettings().withDockAdd(a).withDockAdd(a).withDockAdd(b)
        assertEquals(listOf<AppKey?>(a, b, null, null), s.dock)
        assertEquals(listOf<AppKey?>(null, b, null, null), s.withDockRemove(a).dock)
    }

    @Test
    fun fullDockIgnoresAdd() {
        var s = LauncherSettings()
        repeat(4) { s = s.withDockAdd(AppKey("p$it", "A", 0)) }
        assertFalse(s.hasFreeDockSlot)
        assertEquals(s, s.withDockAdd(a))
    }

    @Test
    fun dockSlotMovesAppWithoutDuplicating() {
        val s = LauncherSettings().withDockAdd(a).withDockSlot(2, a)
        assertEquals(listOf<AppKey?>(null, null, a, null), s.dock)
    }

    @Test
    fun defaultDockFillsOnceAndSurvivesRoundTrip() {
        val filled = LauncherSettings().withDefaultDock(listOf(a, a, b))
        assertEquals(listOf<AppKey?>(a, b, null, null), filled.dock)
        val emptied = filled.withDockRemove(a).withDockRemove(b)
        assertEquals(emptied, emptied.withDefaultDock(listOf(a)))
        val decoded = LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(emptied))
        assertTrue(decoded.dockInitialized)
    }

    @Test
    fun dockResizeKeepsLeadingSlots() {
        val five = LauncherSettings().withDockAdd(a).withDockAdd(b).withDockSize(5)
        assertEquals(listOf<AppKey?>(a, b, null, null, null), five.dock)
        assertEquals(5, five.dockSize)
        assertEquals(listOf<AppKey?>(a, b, null, null), five.withDockSize(4).dock)
        assertEquals(five, five.withDockSize(9))
    }

    @Test
    fun widgetsAddOnceAndRemove() {
        val s = LauncherSettings().withWidgetAdded(5).withWidgetAdded(5).withWidgetAdded(6)
        assertEquals(listOf(5, 6), s.widgets)
        assertEquals(listOf(6), s.withWidgetRemoved(5).widgets)
    }
}
