// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp

private val SWIPE_DOWN_DISTANCE = 48.dp
private const val PINCH_IN_RATIO = 0.75f

/**
 * Watches touches without consuming them. Only the desktop at the start of a
 * downward gesture can pull the shade. The horizontal pager and widget scrolls
 * keep their gestures. The two-finger Settings gesture is unchanged.
 */
@Composable
fun Modifier.homeGestures(
    canSwipeDown: () -> Boolean,
    onSwipeDown: () -> Unit,
    onPinchIn: () -> Unit,
): Modifier {
    val shadeAvailable by rememberUpdatedState(canSwipeDown)
    val swipeDown by rememberUpdatedState(onSwipeDown)
    val pinchIn by rememberUpdatedState(onPinchIn)
    return pointerInput(Unit) {
        val swipeDistance = SWIPE_DOWN_DISTANCE.toPx()
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val startedOnDesktop = shadeAvailable()
            var dragX = 0f
            var dragY = 0f
            var direction = ShadeDragDirection.Undecided
            var startSpan = 0f
            var fired = false
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val down = event.changes.filter { it.pressed }
                if (down.size >= 2 && !fired) {
                    val span = (down[0].position - down[1].position).getDistance()
                    if (startSpan == 0f) {
                        startSpan = span
                    } else if (span < startSpan * PINCH_IN_RATIO) {
                        fired = true
                        pinchIn()
                    }
                } else if (startedOnDesktop && down.size == 1 && startSpan == 0f && !fired) {
                    val delta = down[0].positionChange()
                    dragX += delta.x
                    dragY += delta.y
                    direction = shadeDragDirection(direction, dragX, dragY, touchSlop)
                    if (direction == ShadeDragDirection.Down &&
                        dragY > swipeDistance && shadeAvailable()
                    ) {
                        fired = true
                        swipeDown()
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
}
