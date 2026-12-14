// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGesturePolicyTest {
    @Test fun widgetPageAndTransitionsDoNotOwnDrawerOrShadeGestures() {
        assertEquals(HomeGestureSurface.Widgets, homeGestureSurface(1, 1, false))
        assertEquals(HomeGestureSurface.Widgets, homeGestureSurface(0, 1, false))
        assertEquals(HomeGestureSurface.Widgets, homeGestureSurface(1, 0, false))
        assertEquals(HomeGestureSurface.Desktop, homeGestureSurface(0, 0, false))
    }

    @Test fun drawerOpenedFromTheWidgetsDockStillOwnsItsGesture() {
        assertEquals(HomeGestureSurface.Drawer, homeGestureSurface(1, 1, true))
        assertEquals(HomeGestureSurface.Drawer, homeGestureSurface(0, 0, true))
    }

    @Test fun diagonalPagerSwipeAndAnUpwardDragCannotReverseIntoShadePulls() {
        val initial = ShadeDragDirection.Undecided
        assertEquals(initial, shadeDragDirection(initial, 3f, 4f, 10f))
        val horizontal = shadeDragDirection(initial, 24f, 19f, 10f)
        val upward = shadeDragDirection(initial, 0f, -20f, 10f)
        assertEquals(ShadeDragDirection.Other, horizontal)
        assertEquals(ShadeDragDirection.Other, upward)
        assertEquals(horizontal, shadeDragDirection(horizontal, 6f, 125f, 10f))
        assertEquals(upward, shadeDragDirection(upward, 0f, 150f, 10f))
        assertEquals(ShadeDragDirection.Down, shadeDragDirection(initial, -8f, 24f, 10f))
    }
}
