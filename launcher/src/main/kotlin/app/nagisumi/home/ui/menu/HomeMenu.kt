// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.menu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R

/** One row of the empty-space menu; [onClick] runs, then the menu closes. */
data class HomeMenuItem(val label: String, val onClick: () -> Unit)

/** Small glass menu opened by long-pressing empty home space, at the touch point. */
@Composable
fun HomeMenu(
    anchor: IntOffset,
    items: List<HomeMenuItem>,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    LaunchedEffect(anchor) { haptics.confirm() }
    Popup(
        popupPositionProvider = remember(anchor) { PointMenuPositioner(anchor) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier
                .widthIn(min = 200.dp, max = 320.dp)
                .chromeGlass(NgRadius.Card)
                .padding(vertical = NgSpace.s),
        ) {
            items.forEach { item ->
                BasicText(
                    text = item.label,
                    style = NgType.body.copy(color = NgColors.TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) {
                            item.onClick()
                            onDismiss()
                        }
                        .padding(horizontal = NgSpace.l, vertical = 12.dp),
                )
            }
        }
    }
}

/** Keeps the menu fully on screen, preferring the spot under the finger. */
private class PointMenuPositioner(private val point: IntOffset) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset(
        x = point.x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
        y = point.y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
    )
}
