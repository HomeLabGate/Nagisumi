// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.home.R
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgType

/** A-Z strip on the right edge; drag or tap jumps the grid and ticks on each new letter. */
@Composable
fun LetterScrubber(
    letters: List<Pair<Char, Int>>,
    onJump: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (letters.isEmpty()) return
    val haptics = rememberHaptics()
    var height by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf<Char?>(null) }
    var touchY by remember { mutableStateOf(0f) }

    fun select(y: Float) {
        if (height == 0) return
        touchY = y.coerceIn(0f, height.toFloat())
        val slot = (touchY / height * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val (letter, index) = letters[slot]
        if (letter != active) {
            active = letter
            haptics.tick()
            onJump(index)
        }
    }

    val scrubberLabel = stringResource(R.string.drawer_letter_scrubber)
    Box(modifier.fillMaxHeight().width(20.dp)) {
        Column(
            Modifier
                .fillMaxHeight()
                .width(20.dp)
                // TalkBack gets one node; each letter is a custom action that jumps the grid.
                .clearAndSetSemantics {
                    contentDescription = scrubberLabel
                    customActions = letters.map { (letter, index) ->
                        CustomAccessibilityAction(letter.toString()) {
                            onJump(index)
                            true
                        }
                    }
                }
                .onSizeChanged { height = it.height }
                .pointerInput(letters) {
                    detectTapGestures(onTap = { select(it.y); active = null })
                }
                .pointerInput(letters) {
                    detectDragGestures(
                        onDragStart = { select(it.y) },
                        onDragEnd = { active = null },
                        onDragCancel = { active = null },
                    ) { change, _ ->
                        change.consume()
                        select(change.position.y)
                    }
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { (letter, _) ->
                BasicText(
                    text = letter.toString(),
                    style = NgType.caption.copy(
                        color = if (letter == active) {
                            NgColors.TextPrimary
                        } else {
                            NgColors.TextSecondary
                        },
                    ),
                )
            }
        }
        active?.let { letter ->
            Box(
                Modifier
                    // The bubble floats left of the strip so a thumb does not cover it.
                    .offset {
                        val top = (touchY - BUBBLE_SIZE.toPx() / 2).toInt()
                        IntOffset(-BUBBLE_GAP.roundToPx(), top)
                    }
                    .size(BUBBLE_SIZE)
                    .chromeGlass(NgRadius.Large),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = letter.toString(),
                    style = NgType.title.copy(color = NgColors.TextPrimary),
                )
            }
        }
    }
}

private val BUBBLE_SIZE = 56.dp
private val BUBBLE_GAP = 72.dp
