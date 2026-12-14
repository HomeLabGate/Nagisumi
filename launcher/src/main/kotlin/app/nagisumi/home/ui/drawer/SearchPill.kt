// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R

/** One glass pill with the query field; the Go key launches the top hit. */
@Composable
fun SearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onGo: () -> Unit,
    enabled: Boolean,
    focusOnOpen: Boolean = false,
    modifier: Modifier = Modifier,
    mic: @Composable () -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(focusOnOpen) { if (focusOnOpen) focus.requestFocus() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(NgRadius.Pill)
            .background(NgColors.GlassFill)
            .padding(start = NgSpace.m, end = NgSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                BasicText(
                    text = stringResource(R.string.search_hint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = NgType.body.copy(color = NgColors.TextTertiary),
                )
            }
            BasicTextField(
                enabled = enabled,
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = NgType.body.copy(color = NgColors.TextPrimary),
                cursorBrush = SolidColor(NgColors.TextPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onGo() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        mic()
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(NgSpace.xs))
            val clearLabel = stringResource(R.string.search_clear)
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(NgColors.TextTertiary.copy(alpha = 0.4f))
                    .semantics(mergeDescendants = true) {
                        contentDescription = clearLabel
                        role = Role.Button
                    }
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                BasicText("×", style = NgType.label.copy(color = NgColors.TextPrimary))
            }
        }
    }
}
