// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player.fullplayer

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.theme.NgColors

/** Raised shadows leave visible rings when composited over a bright video surface. */
@Composable
internal fun PlayerOverlayButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 48.dp,
    tint: Color = NgColors.TextPrimary,
) {
    GlassIconButton(icon, contentDescription, onClick, size = size, tint = tint, shadow = false)
}
