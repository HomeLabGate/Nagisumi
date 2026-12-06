// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R

/** Shown on the widgets page until the first widget is added. */
@Composable
fun WidgetsEmptyState(onAddWidget: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NgSpace.l, Alignment.CenterVertically),
    ) {
        BasicText(
            text = stringResource(R.string.widgets_empty),
            style = NgType.title.copy(color = NgColors.TextPrimary, textAlign = TextAlign.Center),
        )
        GlassPill(
            text = stringResource(R.string.widgets_add),
            selected = true,
            onClick = onAddWidget,
        )
    }
}
