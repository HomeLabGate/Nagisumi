// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.LocalHazeState
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.office.R

private val OfficeButtonSize = NgSpace.xxl + NgSpace.s

@Composable
fun OfficeHomeScreen(onAbout: () -> Unit) {
    val title = stringResource(R.string.office_title)
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()

    GlassScreen(
        title = title,
        collapsed = collapsed,
        actions = {
            GlassIconButton(
                icon = Icons.Outlined.Info,
                contentDescription = stringResource(R.string.about_title),
                onClick = onAbout,
                size = OfficeButtonSize,
                hazeState = LocalHazeState.current,
            )
        },
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    NgSpace.xxl,
            ),
        ) {
            item {
                LargeTitle(
                    title = title,
                    subtitle = stringResource(R.string.office_subtitle),
                )
            }
            item {
                EmptyState(
                    icon = Icons.Outlined.Description,
                    title = stringResource(R.string.office_empty_title),
                    body = stringResource(R.string.office_empty_body),
                )
            }
        }
    }
}
