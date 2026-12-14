// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DockAssignmentTest {
    private val alpha = AppKey("test.example.alpha", "Main", 0)
    private val workAlpha = alpha.copy(userId = 10L)
    private val beta = AppKey("test.example.beta", "Main", 0)
    private val before = LauncherSettings(
        dock = listOf(alpha, workAlpha, null, null, beta),
        dockSize = 5,
    )

    @Test
    fun planningAndCancelDoNotChangeEitherSlotAndConfirmMovesOnlyOnce() {
        val preview = requireNotNull(before.planDockAssignment(2, alpha))
        assertTrue(preview.requiresConfirmation)
        assertEquals(0, preview.source)
        assertNull(preview.displaced)
        assertEquals(listOf(alpha, workAlpha, null, null, beta), before.dock)

        val moved = preview.applyTo(before)
        assertEquals(listOf(null, workAlpha, alpha, null, beta), moved.dock)
        assertEquals(moved, preview.applyTo(moved))
    }

    @Test
    fun movingIntoOccupiedLastSlotNamesTheDisplacedPinWithoutSwapping() {
        val preview = requireNotNull(before.planDockAssignment(4, alpha))
        assertEquals(0, preview.source)
        assertEquals(4, preview.destination)
        assertEquals(beta, preview.displaced)
        assertEquals(listOf(null, workAlpha, null, null, alpha), preview.applyTo(before).dock)
    }

    @Test
    fun aNewAppNeedsConfirmationOnlyIfItReplacesAnotherPin() {
        val newKey = AppKey("test.example.new", "Main", 0)
        assertFalse(requireNotNull(before.planDockAssignment(2, newKey)).requiresConfirmation)
        val replace = requireNotNull(before.planDockAssignment(4, newKey))
        assertTrue(replace.requiresConfirmation)
        assertNull(replace.source)
        assertEquals(beta, replace.displaced)
    }

    @Test
    fun sameSlotHiddenAppAndInvalidIndexAreNoOps() {
        assertNull(before.planDockAssignment(0, alpha))
        assertNull(before.planDockAssignment(5, alpha))
        assertNull(before.withHidden(alpha, true).planDockAssignment(3, alpha))
        // The same component in another profile remains distinct.
        assertNotNull(before.planDockAssignment(0, workAlpha))
    }

    @Test
    fun staleSourceOrDestinationForcesAReplanButOtherChangesAreKept() {
        val plan = requireNotNull(before.planDockAssignment(4, alpha))
        val newerPin = AppKey("test.example.new", "Main", 0)
        val sourceChanged = before.withDockSlot(3, alpha)
        val destinationChanged = before.withDockSlot(4, newerPin)
        assertEquals(sourceChanged, plan.applyTo(sourceChanged))
        assertEquals(destinationChanged, plan.applyTo(destinationChanged))
        val unrelated = before.withDockSlot(3, newerPin)
        assertEquals(listOf(null, workAlpha, null, newerPin, alpha), plan.applyTo(unrelated).dock)
    }
}
