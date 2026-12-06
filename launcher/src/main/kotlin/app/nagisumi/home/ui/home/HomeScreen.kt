// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType

private const val DOCK_SLOTS = 4
private val DockSlotSize = 56.dp

/** Home page: clock and date top-left, empty glass dock floating above the gesture bar. */
@Composable
fun HomeScreen(
    clock: ClockState,
    onClockClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NgColors.HomeScrimTop, NgColors.HomeScrimBottom),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = NgSpace.screenH),
    ) {
        Column(modifier = Modifier.align(Alignment.TopStart).padding(top = NgSpace.xl)) {
            BasicText(
                text = clock.time,
                style = NgType.clockLarge.copy(color = NgColors.TextPrimary),
                modifier = Modifier.clickable(onClick = onClockClick),
            )
            BasicText(
                text = clock.date,
                style = NgType.body.copy(color = NgColors.TextSecondary),
            )
        }
        Dock(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = NgSpace.l))
    }
}

/** Empty frame; task 019 fills the slots with apps. */
@Composable
private fun Dock(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .chromeGlass(NgRadius.Pill)
            .padding(NgSpace.m),
        horizontalArrangement = Arrangement.spacedBy(NgSpace.l),
    ) {
        repeat(DOCK_SLOTS) {
            Box(
                modifier = Modifier
                    .size(DockSlotSize)
                    .clip(CircleShape)
                    .background(NgColors.TextTertiary.copy(alpha = 0.15f)),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun HomeScreenPreview() {
    NagisumiTheme {
        HomeScreen(clock = ClockState("9:41", "Sunday, 6 December"), onClockClick = {})
    }
}
