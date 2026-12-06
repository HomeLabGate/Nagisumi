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
