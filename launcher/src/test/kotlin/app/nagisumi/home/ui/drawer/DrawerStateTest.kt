// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.DraggableAnchors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalFoundationApi::class)
class DrawerStateTest {
    private fun closedDrawer() = DrawerState(DrawerValue.Closed).apply {
        draggable.updateAnchors(
            DraggableAnchors {
                DrawerValue.Closed at 2340f
                DrawerValue.Open at 0f
            },
        )
    }

    @Test
    fun releaseFinishesBatchedOpeningSwipe() {
        val state = closedDrawer()
        // A54 cold swipe: the last move stopped 18 px short of the midpoint.
        state.draggable.dispatchRawDelta(-1152f)
        state.finishOpeningDrag(travel = 1200f, lastDelta = -27f)
        assertEquals(1161f, state.draggable.offset, 0f)
        assertEquals(DrawerValue.Open, state.draggable.targetValue)
    }

    @Test
    fun releaseLeavesUnclaimedShortReversedAndCompletedDragsAlone() {
        val state = closedDrawer()
        state.finishOpeningDrag(1200f, -1200f)
        assertEquals(2340f, state.draggable.offset, 0f)
        state.draggable.dispatchRawDelta(-1059f)
        state.finishOpeningDrag(1169f, -110f)
        state.finishOpeningDrag(1200f, 12f)
        assertEquals(1281f, state.draggable.offset, 0f)
        state.draggable.dispatchRawDelta(-200f)
        state.finishOpeningDrag(1300f, -20f)
        assertEquals(1081f, state.draggable.offset, 0f)
    }

    @Test
    fun settleAtCurrentAnchorDoesNotThrow() = runBlocking {
        val state = DrawerState(DrawerValue.Open)
        state.draggable.updateAnchors(
            DraggableAnchors {
                DrawerValue.Closed at 1_000f
                DrawerValue.Open at 0f
            },
        )

        state.draggable.settle(0f)

        assertEquals(DrawerValue.Open, state.draggable.settledValue)
        assertEquals(0f, state.draggable.offset, 0f)
    }
}
