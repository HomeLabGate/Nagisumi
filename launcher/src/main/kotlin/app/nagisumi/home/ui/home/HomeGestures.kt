// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp

private val SWIPE_DOWN_DISTANCE = 48.dp
private const val PINCH_IN_RATIO = 0.75f

/**
 * Watches touches without consuming them (Initial pass), so the drawer's vertical drag and the
 * pager keep working. Fires [onSwipeDown] after a 48 dp downward drag and [onPinchIn] when two
 * fingers close to 75% of their starting distance. Each fires at most once per gesture.
 * Double-tap to lock is deliberately absent (OPEN_QUESTIONS Q6).
 */
fun Modifier.homeGestures(onSwipeDown: () -> Unit, onPinchIn: () -> Unit): Modifier =
    pointerInput(onSwipeDown, onPinchIn) {
        val swipeDistance = SWIPE_DOWN_DISTANCE.toPx()
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var dragY = 0f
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
                        onPinchIn()
                    }
                } else if (down.size == 1 && startSpan == 0f && !fired) {
                    dragY += down[0].positionChange().y
                    if (dragY > swipeDistance) {
                        fired = true
                        onSwipeDown()
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
