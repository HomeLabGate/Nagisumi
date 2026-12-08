// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.FloatingNavReserve
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.NgSwitch
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.data.prefs.Settings
import app.nagisumi.feed.R

@Composable
internal fun FeedSettingsScreen(model: FeedModel, onFolders: () -> Unit, onAbout: () -> Unit) {
    val title = stringResource(R.string.feed_settings)
    val settings by model.settings.collectAsStateWithLifecycle(Settings())
    val list = rememberLazyListState()
    val collapsed by list.collapsedState()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        FloatingNavReserve

    GlassScreen(title, collapsed) { modifier ->
        LazyColumn(
            modifier,
            state = list,
            contentPadding = PaddingValues(bottom = bottom),
            verticalArrangement = Arrangement.spacedBy(NgSpace.s),
        ) {
            item { LargeTitle(title) }
            item {
                SectionCard {
                    SettingsRow(
                        stringResource(R.string.feed_folders),
                        icon = Icons.Outlined.FolderOpen,
                        onClick = onFolders,
                    )
                    SettingsRow(
                        stringResource(R.string.feed_keep_screen_on),
                        trailing = {
                            NgSwitch(settings.keepScreenOn) {
                                model.update { model.preferences.setKeepScreenOn(it) }
                            }
                        },
                    )
                    SettingsRow(
                        stringResource(R.string.feed_autoscroll),
                        trailing = {
                            NgSwitch(settings.autoScroll) {
                                model.update { model.preferences.setAutoScroll(it) }
                            }
                        },
                    )
                    SettingsRow(
                        stringResource(R.string.about_title),
                        icon = Icons.Outlined.Info,
                        onClick = onAbout,
                    )
                }
            }
        }
    }
}
