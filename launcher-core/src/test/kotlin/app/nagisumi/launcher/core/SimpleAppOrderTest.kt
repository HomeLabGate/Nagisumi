// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SimpleAppOrderTest {
    private val keys = List(32) { AppKey("test.example.tile${it / 2}", "Main", (it % 2).toLong()) }

    @Test
    fun crossingFullPageShiftsNeighborsAndRoundTrips() {
        val draft = SimpleAppOrder.move(keys, keys.first(), 16)
        assertEquals(keys.drop(1).take(16), draft.take(16))
        assertEquals(keys.first(), draft[16])
        val saved = LauncherSettings(simpleOrder = SimpleAppOrder.merge(keys, draft, keys))
        val reloaded = LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(saved))
        assertEquals(draft, reloaded.simpleOrder)
        assertEquals(keys, SimpleAppOrder.merge(draft, keys, keys))
    }

    @Test
    fun inactiveProfileKeepsItsPositionAndNewInstallAppends() {
        val original = keys.take(6)
        val visible = original - original[1]
        val draft = SimpleAppOrder.moveNear(visible, keys[0], keys[3], after = true)
        val merged = SimpleAppOrder.merge(original, draft, visible + keys[6])
        assertEquals(keys[1], merged[1])
        assertEquals(keys[6], merged.last())
        assertEquals(draft + keys[6], SimpleAppOrder.visible(merged, visible + keys[6]))
    }

    @Test
    fun removalDuringDragCannotReinsertAVisibleShortcutOrOverwriteANewOne() {
        val draft = SimpleAppOrder.move(keys, keys[1], 25)
        val visible = keys - keys[1]
        val merged = SimpleAppOrder.merge(keys, draft, visible)
        assertEquals(visible, SimpleAppOrder.visible(merged, visible))
        assertEquals(merged.size, merged.distinct().size)
    }

    @Test
    fun accessibleAfterAndBeforeUseStableTargetsRatherThanOldIndices() {
        val original = keys.take(5)
        assertEquals(listOf(keys[1], keys[2], keys[0], keys[3], keys[4]),
            SimpleAppOrder.moveNear(original, keys[0], keys[2], true))
        assertEquals(listOf(keys[0], keys[4], keys[1], keys[2], keys[3]),
            SimpleAppOrder.moveNear(original, keys[4], keys[1], false))
        assertEquals(original, SimpleAppOrder.moveNear(original, keys[4], keys[7], false))
    }
}
