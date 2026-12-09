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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.home.R

/** Small pills, one per page; the current page's pill is wider and brighter. */
@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val reduced = NgMotion.rememberReduced()
    val label = stringResource(R.string.home_page_indicator, current + 1, count)
    Row(
        modifier.clearAndSetSemantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(count) { index ->
            val active = index == current
            val width = animateDpAsState(
                if (active) 18.dp else 6.dp,
                NgMotion.springOrFade(reduced),
            )
            val color = animateColorAsState(
                if (active) NgColors.TextPrimary else NgColors.TextTertiary,
                NgMotion.gentleOrFade(reduced),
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
