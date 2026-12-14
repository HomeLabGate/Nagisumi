// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.home.R
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgType

/** The start/end position mirrors with the rest of the drawer in RTL. */
@Composable
fun LetterScrubber(
    letters: List<Pair<Char, Int>>,
    onJump: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (letters.isEmpty()) return
    val haptics = rememberHaptics()
    val jump by rememberUpdatedState(onJump)
    var height by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf<Char?>(null) }
    var touchY by remember { mutableStateOf(0f) }
    val label = stringResource(R.string.drawer_letter_scrubber)
    val minLine = with(LocalDensity.current) { NgType.caption.lineHeight.toDp() } + 4.dp
    var choosing by remember { mutableStateOf(false) }
    val actions = remember(letters) {
        // Compose has a finite per-node action ID pool. The picker exposes every letter.
        railAnchors(letters.size, 20).map { section ->
            val (letter, index) = letters[section]
            CustomAccessibilityAction(letter.toString()) {
                jump(index)
                true
            }
        }
    }

    BoxWithConstraints(modifier.fillMaxHeight().width(DrawerRailWidth)) {
        val slots = (maxHeight / minLine).toInt().coerceAtLeast(1)
        val anchors = remember(letters.size, slots) { railAnchors(letters.size, slots) }

        fun select(y: Float, dragging: Boolean) {
            if (height <= 0) return
            touchY = y.coerceIn(0f, height.toFloat())
            val fraction = touchY / height
            val slot = if (dragging) {
                railDrag(anchors, letters.size, fraction)
            } else railTap(anchors, fraction)
            val (letter, index) = letters.getOrNull(slot ?: return) ?: return
            if (letter != active) {
                active = letter
                haptics.tick()
                jump(index)
            }
        }

        Column(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .clearAndSetSemantics {
                    contentDescription = label
                    role = Role.Button
                    onClick(label) { choosing = true; true }
                    customActions = actions
                }
                .onSizeChanged { height = it.height }
                .pointerInput(letters, anchors) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        try {
                            val start = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                waitForRailDrag(down) { select(it.position.y, false) }
                            }
                            // An up/cancellation inside the timeout returns a completed result;
                            // only the timeout itself opens the picker.
                            if (start == null) {
                                choosing = true
                                return@awaitEachGesture
                            }
                            val drag = start.change ?: return@awaitEachGesture
                            drag.consume()
                            select(drag.position.y, true)
                            while (true) {
                                val change = awaitPointerEvent().changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                // The final move can be delivered with UP on real touch hardware.
                                select(change.position.y, true)
                                change.consume()
                                if (!change.pressed) break
                            }
                        } finally {
                            active = null
                        }
                    }
                },
        ) {
            for (slot in anchors) {
                val letter = letters[slot].first
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = letter.toString(),
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        style = NgType.caption.copy(
                            color = if (letter == active) NgColors.TextPrimary
                            else NgColors.TextSecondary,
                        ),
                    )
                }
            }
        }
        DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
            for ((letter, index) in letters) {
                DropdownMenuItem(
                    text = { BasicText(letter.toString(), style = NgType.body.copy(
                        color = NgColors.TextPrimary,
                    )) },
                    onClick = { choosing = false; jump(index) },
                )
            }
        }
        active?.let { letter ->
            Box(
                Modifier
                    .offset {
                        val bubble = BUBBLE_SIZE.toPx()
                        val top = (touchY - bubble / 2).coerceIn(
                            0f, (height - bubble).coerceAtLeast(0f),
                        )
                        IntOffset(-BUBBLE_GAP.roundToPx(), top.toInt())
                    }
                    .size(BUBBLE_SIZE)
                    .chromeGlass(NgRadius.Large),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = letter.toString(),
                    maxLines = 1,
                    style = NgType.title.copy(color = NgColors.TextPrimary),
                )
            }
        }
    }
}

private data class RailDragStart(val change: PointerInputChange?)

private suspend fun AwaitPointerEventScope.waitForRailDrag(
    down: PointerInputChange,
    onTap: (PointerInputChange) -> Unit,
): RailDragStart {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
            ?: return RailDragStart(null)
        if (change.isConsumed) return RailDragStart(null)
        if (!change.pressed) {
            change.consume()
            onTap(change)
            return RailDragStart(null)
        }
        if ((change.position - down.position).getDistance() >= viewConfiguration.touchSlop) {
            return RailDragStart(change)
        }
    }
}

internal val DrawerRailWidth = 48.dp
private val BUBBLE_SIZE = 48.dp
private val BUBBLE_GAP = 56.dp
