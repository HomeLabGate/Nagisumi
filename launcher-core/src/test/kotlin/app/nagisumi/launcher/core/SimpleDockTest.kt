// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleDockTest {
    private val keys = List(6) { AppKey("test.example.app${it / 2}", "Main", (it % 2).toLong()) }
    private val standard = LauncherSettings(dock = keys.take(5), dockSize = 5, dockInitialized = true)
    private val simple = DockSurface.Simple

    @Test
    fun legacyDataSeedsOnceAndModeSwitchPreservesBothDocks() {
        val legacy = LauncherSettingsCodec.decode(
            LauncherSettingsCodec.encode(standard).replace("\"simpleDock\":null,", ""),
        )
        assertNull(legacy.simpleDock)
        assertEquals(keys.take(4), legacy.dockFor(simple))
        val first = legacy.copy(simpleHome = true).withInitialSimpleDock()
        val switched = first.copy(simpleHome = false).withDockSlot(0, keys[5])
            .copy(simpleHome = true).withInitialSimpleDock()
        val reloaded = LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(switched))
        assertEquals(keys.take(4), reloaded.simpleDock)
        assertEquals(keys[5], reloaded.dock.first())
        assertEquals(keys[4], reloaded.dock.last())
        assertEquals(switched, reloaded)
    }

    @Test
    fun replaceAndMoveConfirmInSimpleDockOnlyAndStalePreviewIsRejected() {
        val before = standard.copy(simpleHome = true).withInitialSimpleDock()
        val replace = requireNotNull(before.planDockAssignment(0, keys[5], simple))
        assertTrue(replace.requiresConfirmation)
        assertEquals(keys[0], replace.displaced)
        val moved = replace.applyTo(before)
        assertEquals(standard.dock, moved.dock)
        assertEquals(listOf(keys[5], keys[1], keys[2], keys[3]), moved.simpleDock)
        assertEquals(moved, replace.applyTo(moved))
        val move = requireNotNull(moved.planDockAssignment(3, keys[1], simple))
        assertEquals(1, move.source)
        assertEquals(listOf(keys[5], null, keys[2], keys[1]), move.applyTo(moved).simpleDock)
        val add = requireNotNull(moved.withDockRemove(keys[1], simple)
            .planDockAssignment(1, keys[0], simple))
        assertFalse(add.requiresConfirmation)
    }

    @Test
    fun globalHideRemovesBothPinsAndRestoreMakesTheAppReachableAgain() {
        val before = standard.copy(simpleHome = true).withInitialSimpleDock()
        val hidden = before.withHidden(keys[1], true)
        assertFalse(keys[1] in hidden.dock)
        assertFalse(keys[1] in hidden.dockFor(simple))
        assertNull(hidden.planDockAssignment(1, keys[1], simple))
        val restored = hidden.withHidden(keys[1], false)
        assertFalse(keys[1] in restored.hidden)
        assertFalse(keys[1] in restored.dockFor(simple))
    }
}
