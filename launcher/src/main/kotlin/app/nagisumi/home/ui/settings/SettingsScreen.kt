// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.home.R

/** Placeholder opened by the pinch gesture; task 024 fills in the real sections. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.settings_title)
    GlassScreen(title = title, collapsed = collapsed, onBack = onBack) { contentModifier ->
        LazyColumn(modifier = contentModifier, state = listState) {
            item { LargeTitle(title = title) }
        }
    }
}
