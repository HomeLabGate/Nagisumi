// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R

/** Dismissible glass card offering to make Nagisumi the home app. */
@Composable
fun DefaultHomeCard(
    onSetDefault: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissLabel = stringResource(R.string.home_prompt_dismiss)
    Row(
        modifier
            .fillMaxWidth()
            .chromeGlass(NgRadius.Card)
            .padding(NgSpace.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NgSpace.m),
    ) {
        BasicText(
            text = stringResource(R.string.home_prompt_title),
            style = NgType.label.copy(color = NgColors.TextPrimary),
            modifier = Modifier.weight(1f),
        )
        GlassPill(
            text = stringResource(R.string.home_prompt_action),
            selected = true,
            onClick = onSetDefault,
        )
        BasicText(
            text = "×",
            style = NgType.title.copy(color = NgColors.TextSecondary),
            modifier = Modifier
                .semantics { contentDescription = dismissLabel }
                .clickable(onClick = onDismiss)
                .padding(horizontal = NgSpace.s),
        )
    }
}
