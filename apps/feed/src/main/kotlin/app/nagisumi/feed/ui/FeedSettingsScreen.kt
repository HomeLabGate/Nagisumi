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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Info
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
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
import app.nagisumi.core.servers.accounts.SharedAccountsClient
import app.nagisumi.feed.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun FeedSettingsScreen(
    model: FeedModel,
    onFolders: () -> Unit,
    onDuplicates: () -> Unit,
    onAbout: () -> Unit,
) {
    val title = stringResource(R.string.feed_settings)
    val loaded by model.privacy.collectAsStateWithLifecycle()
    val settings = loaded ?: return
    val session by model.session.collectAsStateWithLifecycle()
    var verifying by remember { mutableStateOf<PinAction?>(null) }
    var settingPin by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val resources = LocalResources.current
    val sharedAvailable by produceState(false) {
        value = withContext(Dispatchers.IO) { SharedAccountsClient.isAvailable(context) }
    }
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
                        stringResource(R.string.feed_duplicates),
                        icon = Icons.Outlined.ContentCopy,
                        onClick = onDuplicates,
                    )
                }
            }
            if (sharedAvailable) {
                item {
                    SectionCard {
                        SettingsRow(
                            stringResource(R.string.feed_use_shared_servers),
                            subtitle = stringResource(
                                R.string.feed_use_shared_servers_subtitle,
                            ),
                            icon = Icons.Outlined.FolderOpen,
                            onClick = {
                                model.importSharedAccounts(context) { count ->
                                    val message = if (count == null || count == 0) {
                                        resources.getString(R.string.feed_shared_servers_none)
                                    } else {
                                        resources.getString(
                                            R.string.feed_shared_servers_imported,
                                            count,
                                        )
                                    }
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    }
                }
            }
            item {
                SectionCard(title = stringResource(R.string.feed_privacy)) {
                    SettingsRow(
                        stringResource(
                            if (settings.hasPin) R.string.feed_change_pin
                            else R.string.feed_set_pin,
                        ),
                        icon = Icons.Outlined.Password,
                        onClick = {
                            if (settings.hasPin) verifying = PinAction.CHANGE
                            else settingPin = true
                        },
                    )
                    if (settings.hasPin) {
                        SettingsRow(
                            stringResource(R.string.feed_remove_pin),
                            subtitle = stringResource(R.string.feed_remove_pin_body),
                            icon = Icons.Outlined.Lock,
                            onClick = { verifying = PinAction.REMOVE },
                        )
                        SettingsRow(
                            stringResource(R.string.feed_require_pin),
                            subtitle = stringResource(R.string.feed_background_lock),
                            icon = Icons.Outlined.Lock,
                            trailing = {
                                NgSwitch(settings.requirePinOnLaunch) {
                                    model.unlock()
                                    model.update { model.preferences.setRequirePinOnLaunch(it) }
                                }
                            },
                        )
                        SettingsRow(
                            stringResource(R.string.feed_reveal),
                            icon = Icons.Outlined.Visibility,
                            trailing = {
                                NgSwitch(session.hiddenRevealed) {
                                    if (it) verifying = PinAction.REVEAL
                                    else model.revealHidden(false)
                                }
                            },
                        )
                    }
                    SettingsRow(
                        stringResource(R.string.feed_block_screenshots),
                        icon = Icons.Outlined.Screenshot,
                        trailing = {
                            NgSwitch(settings.secureScreen) {
                                model.update { model.preferences.setSecureScreen(it) }
                            }
                        },
                    )
                }
            }
            item {
                SectionCard {
                    SettingsRow(
                        stringResource(R.string.about_title),
                        icon = Icons.Outlined.Info,
                        onClick = onAbout,
                    )
                }
            }
        }
    }
    verifying?.let { action ->
        PinPrompt(
            when (action) {
                PinAction.CHANGE -> R.string.feed_change_pin
                PinAction.REMOVE -> R.string.feed_remove_pin
                PinAction.REVEAL -> R.string.feed_reveal
            },
            model::verifyPin,
            onAccepted = {
                when (action) {
                    PinAction.CHANGE -> settingPin = true
                    PinAction.REMOVE -> model.removePin()
                    PinAction.REVEAL -> model.revealHidden(true)
                }
            },
            onDismiss = { verifying = null },
        )
    }
    if (settingPin) SetPinDialog(model) { settingPin = false }
}

private enum class PinAction { CHANGE, REMOVE, REVEAL }
