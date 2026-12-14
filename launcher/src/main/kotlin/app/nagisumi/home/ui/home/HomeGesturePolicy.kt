// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import kotlin.math.abs

internal enum class HomeGestureSurface { Desktop, Widgets, Drawer }

internal fun homeGestureSurface(
    page: Int,
    settledPage: Int,
    drawerVisible: Boolean,
): HomeGestureSurface = when {
    drawerVisible -> HomeGestureSurface.Drawer
    page == 0 && settledPage == 0 -> HomeGestureSurface.Desktop
    else -> HomeGestureSurface.Widgets
}

internal enum class ShadeDragDirection { Undecided, Down, Other }

/** Keep a horizontal or upward gesture from turning into a shade pull on reversal. */
internal fun shadeDragDirection(
    current: ShadeDragDirection,
    x: Float,
    y: Float,
    touchSlop: Float,
): ShadeDragDirection = when {
    current != ShadeDragDirection.Undecided -> current
    maxOf(abs(x), abs(y)) < touchSlop -> current
    y > abs(x) -> ShadeDragDirection.Down
    else -> ShadeDragDirection.Other
}
