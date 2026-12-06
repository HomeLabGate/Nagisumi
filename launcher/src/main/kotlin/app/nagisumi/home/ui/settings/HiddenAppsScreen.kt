// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.common.AppIcon
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey

/** Lists hidden apps with an Unhide action. */
@Composable
fun HiddenAppsScreen(
    apps: List<AppEntry>,
    iconLoader: IconLoader,
    onUnhide: (AppKey) -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.hidden_apps_title)
    GlassScreen(title = title, collapsed = collapsed, onBack = onBack) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            item { LargeTitle(title = title) }
            if (apps.isEmpty()) {
                item {
                    BasicText(
                        text = stringResource(R.string.hidden_apps_empty),
                        style = NgType.body.copy(color = NgColors.TextSecondary),
                        modifier = Modifier.padding(horizontal = NgSpace.screenH),
                    )
                }
            }
            items(apps, key = { it.key.serialize() }) { app ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = NgSpace.screenH, vertical = NgSpace.s),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NgSpace.l),
                ) {
                    AppIcon(app.key, iconLoader, size = 44.dp)
                    BasicText(
                        text = app.label,
                        style = NgType.body.copy(color = NgColors.TextPrimary),
                        modifier = Modifier.weight(1f),
                    )
                    GlassPill(
                        text = stringResource(R.string.hidden_apps_unhide),
                        selected = false,
                        onClick = { onUnhide(app.key) },
                    )
                }
            }
        }
    }
}
