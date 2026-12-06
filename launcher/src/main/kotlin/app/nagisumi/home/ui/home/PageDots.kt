// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius

/** Small pills, one per page; the current page's pill is wider and brighter. */
@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { index ->
            val active = index == current
            val width = animateDpAsState(if (active) 18.dp else 6.dp, NgMotion.spring())
            val color = animateColorAsState(
                if (active) NgColors.TextPrimary else NgColors.TextTertiary,
                NgMotion.gentle(),
            )
            Box(
                Modifier
                    .width(width.value)
                    .height(6.dp)
                    .clip(NgRadius.Pill)
                    .background(color.value),
            )
        }
    }
}
