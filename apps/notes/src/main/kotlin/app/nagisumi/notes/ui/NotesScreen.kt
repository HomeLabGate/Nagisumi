// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.notes.R

@Composable
fun NotesScreen(onAbout: () -> Unit) {
    val title = stringResource(R.string.notes_title)
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()

    GlassScreen(title = title, collapsed = collapsed) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            item {
                LargeTitle(
                    title = title,
                    subtitle = stringResource(R.string.notes_empty),
                )
            }
            item {
                SectionCard {
                    SettingsRow(
                        title = stringResource(R.string.about_title),
                        subtitle = stringResource(R.string.about_summary),
                        onClick = onAbout,
                    )
                }
            }
        }
    }
}
