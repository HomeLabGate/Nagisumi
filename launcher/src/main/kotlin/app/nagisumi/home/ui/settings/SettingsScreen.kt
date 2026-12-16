// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.nagisumi.home.system.HomeBadgeListener
import app.nagisumi.home.system.HomeLock
import androidx.compose.ui.res.stringResource
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.NgSwitch
import app.nagisumi.core.design.components.RowDivider
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SegmentedToggle
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.home.data.IconPackInfo
import app.nagisumi.launcher.core.IconStyle
import app.nagisumi.launcher.core.LauncherSettings
import app.nagisumi.launcher.core.NotificationBadgeMode

/** One UI-style launcher settings; every change is written straight to the settings store. */
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    iconPacks: List<IconPackInfo>,
    isDefaultHome: Boolean,
    versionName: String,
    onEdit: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onSetDefaultHome: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onOpenSuiteApps: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenVoice: () -> Unit,
    onExport: () -> Unit,
    onRestore: () -> Unit,
    onOpenSource: () -> Unit,
    onOpenLicences: () -> Unit,
    onOpenCrashLog: () -> Unit,
    onBack: () -> Unit,
    updatesSection: @Composable () -> Unit,
) {
    val context = LocalContext.current
    var lockAuthorized by remember(context) { mutableStateOf(HomeLock.authorized(context)) }
    var badgeAccess by remember(context) { mutableStateOf(HomeBadgeListener.hasAccess(context)) }
    val requestLock = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        lockAuthorized = HomeLock.authorized(context)
        if (lockAuthorized) onEdit { it.copy(doubleTapLock = true) }
    }
    LifecycleResumeEffect(context) {
        lockAuthorized = HomeLock.authorized(context)
        badgeAccess = HomeBadgeListener.hasAccess(context)
        onPauseOrDispose {}
    }
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.settings_title)
    val columnBase = LauncherSettings.COLUMN_OPTIONS.first
    val dockBase = LauncherSettings.DOCK_SIZES.first
    val columnOptions = LauncherSettings.COLUMN_OPTIONS.map { it.toString() }
    val dockOptions = LauncherSettings.DOCK_SIZES.map { it.toString() }

    GlassScreen(title = title, collapsed = collapsed, onBack = onBack) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            item { LargeTitle(title = title) }
            item {
                SectionCard(title = stringResource(R.string.settings_section_home)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_simple_home),
                        subtitle = stringResource(R.string.settings_simple_home_summary),
                        trailing = {
                            NgSwitch(
                                checked = settings.simpleHome,
                                onChange = { on -> onEdit { it.copy(simpleHome = on) } },
                            )
                        },
                    )
                    if (settings.simpleHome) {
                        RowDivider()
                        SettingsRow(
                            title = stringResource(R.string.settings_simple_home_labels),
                            trailing = {
                                NgSwitch(
                                    checked = settings.simpleHomeLabels,
                                    onChange = { on ->
                                        onEdit { it.copy(simpleHomeLabels = on) }
                                    },
                                )
                            },
                        )
                    }
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_double_tap_lock),
                        subtitle = stringResource(R.string.settings_double_tap_lock_summary),
                        trailing = {
                            NgSwitch(
                                checked = settings.doubleTapLock && lockAuthorized,
                                onChange = { enabled ->
                                    if (!enabled) {
                                        onEdit { it.copy(doubleTapLock = false) }
                                        HomeLock.revoke(context)
                                    } else if (lockAuthorized) {
                                        onEdit { it.copy(doubleTapLock = true) }
                                    } else {
                                        runCatching { requestLock.launch(HomeLock.request(context)) }
                                            .onFailure {
                                                Toast.makeText(
                                                    context,
                                                    R.string.settings_double_tap_lock_unavailable,
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                    }
                                },
                            )
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_notification_badges),
                        subtitle = stringResource(R.string.settings_badges_summary),
                    )
                    SegmentedToggle(
                        options = listOf(
                            stringResource(R.string.settings_badges_off),
                            stringResource(R.string.settings_badges_dot),
                            stringResource(R.string.settings_badges_count),
                        ),
                        selected = settings.notificationBadges.ordinal,
                        onSelect = { index ->
                            onEdit { it.copy(notificationBadges = NotificationBadgeMode.entries[index]) }
                        },
                    )
                    if (badgeAccess || settings.notificationBadges != NotificationBadgeMode.OFF) {
                        SettingsRow(
                            title = stringResource(
                                if (badgeAccess) R.string.settings_badges_allowed
                                else R.string.settings_badges_needs_access,
                            ),
                            trailing = {
                                GlassPill(
                                    text = stringResource(R.string.settings_badges_access),
                                    selected = false,
                                    onClick = {
                                        runCatching { context.startActivity(HomeBadgeListener.settings()) }
                                            .onFailure {
                                                Toast.makeText(context,
                                                    R.string.settings_badges_unavailable,
                                                    Toast.LENGTH_SHORT).show()
                                            }
                                    },
                                )
                            },
                        )
                    }
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_default_home),
                        subtitle = stringResource(
                            if (isDefaultHome) {
                                R.string.settings_default_home_yes
                            } else {
                                R.string.settings_default_home_no
                            },
                        ),
                        trailing = if (isDefaultHome) {
                            null
                        } else {
                            {
                                GlassPill(
                                    text = stringResource(R.string.home_prompt_action),
                                    selected = true,
                                    onClick = onSetDefaultHome,
                                )
                            }
                        },
                    )
                }
            }
            item {
                IconLookSection(settings, iconPacks, onEdit)
            }
            item {
                SectionCard(title = stringResource(R.string.settings_section_drawer)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_columns),
                        trailing = {
                            SegmentedToggle(
                                options = columnOptions,
                                selected = settings.drawerColumns - columnBase,
                                onSelect = { index ->
                                    onEdit { it.copy(drawerColumns = columnBase + index) }
                                },
                            )
                        },
                    )
                    RowDivider()
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_show_suite_apps),
                        subtitle = stringResource(R.string.settings_show_suite_apps_summary),
                        trailing = {
                            NgSwitch(
                                checked = settings.showSuiteAppsInDrawer,
                                onChange = { on ->
                                    onEdit { it.copy(showSuiteAppsInDrawer = on) }
                                },
                            )
                        },
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_open_keyboard),
                        subtitle = stringResource(R.string.settings_open_keyboard_summary),
                        trailing = {
                            NgSwitch(
                                checked = settings.openKeyboardOnDrawer,
                                onChange = { on -> onEdit { it.copy(openKeyboardOnDrawer = on) } },
                            )
                        },
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.settings_section_dock)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_dock_size),
                        trailing = {
                            SegmentedToggle(
                                options = dockOptions,
                                selected = settings.dockSize - dockBase,
                                onSelect = { index ->
                                    onEdit { it.withDockSize(dockBase + index) }
                                },
                            )
                        },
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.settings_section_apps)) {
                    SettingsRow(
                        title = stringResource(R.string.hidden_apps_title),
                        subtitle = stringResource(
                            R.string.settings_hidden_count,
                            settings.hidden.size,
                        ),
                        onClick = onOpenHiddenApps,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.suite_apps_title),
                        subtitle = stringResource(R.string.suite_apps_summary),
                        onClick = onOpenSuiteApps,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.default_apps_title),
                        subtitle = stringResource(R.string.default_apps_summary),
                        onClick = onOpenDefaultApps,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_servers),
                        subtitle = stringResource(R.string.settings_servers_summary),
                        onClick = onOpenServers,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_voice),
                        subtitle = stringResource(R.string.settings_voice_summary),
                        onClick = onOpenVoice,
                    )
                }
            }
            item { updatesSection() }
            item {
                SectionCard(title = stringResource(R.string.settings_section_backup)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_export),
                        onClick = onExport,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_restore),
                        onClick = onRestore,
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.settings_section_about)) {
                    SettingsRow(
                        title = stringResource(R.string.settings_version),
                        subtitle = versionName,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_based_on),
                        subtitle = stringResource(R.string.settings_source),
                        onClick = onOpenSource,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_licences),
                        subtitle = stringResource(R.string.settings_licences_summary),
                        onClick = onOpenLicences,
                    )
                    RowDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_crash_log),
                        subtitle = stringResource(R.string.settings_crash_log_summary),
                        onClick = onOpenCrashLog,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedPill() {
    GlassPill(
        text = stringResource(R.string.default_apps_selected),
        selected = true,
        onClick = {},
    )
}


@Composable
internal fun LauncherLookScreen(
    settings: LauncherSettings,
    iconPacks: List<IconPackInfo>,
    onEdit: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onBack: () -> Unit,
) {
    val list = rememberLazyListState()
    val collapsed by list.collapsedState()
    val title = stringResource(R.string.settings_section_look)
    GlassScreen(title = title, collapsed = collapsed, onBack = onBack) { modifier ->
        LazyColumn(modifier, state = list, contentPadding = PaddingValues(bottom = NgSpace.xxl)) {
            item { LargeTitle(title) }
            item { IconLookSection(settings, iconPacks, onEdit, showTitle = false) }
        }
    }
}

@Composable
private fun IconLookSection(
    settings: LauncherSettings,
    iconPacks: List<IconPackInfo>,
    onEdit: ((LauncherSettings) -> LauncherSettings) -> Unit,
    showTitle: Boolean = true,
) {
    SectionCard(title = if (showTitle) stringResource(R.string.settings_section_look) else null) {
        SettingsRow(
            title = stringResource(R.string.settings_icon_system),
            subtitle = stringResource(R.string.settings_icon_system_summary),
            trailing = if (settings.iconStyle == IconStyle.SYSTEM) {
                { SelectedPill() }
            } else {
                null
            },
            onClick = { onEdit { it.withIconStyle(IconStyle.SYSTEM) } },
        )
        RowDivider()
        SettingsRow(
            title = stringResource(R.string.settings_icon_themed),
            subtitle = stringResource(R.string.settings_icon_themed_summary),
            trailing = if (settings.iconStyle == IconStyle.THEMED) {
                { SelectedPill() }
            } else {
                null
            },
            onClick = { onEdit { it.withIconStyle(IconStyle.THEMED) } },
        )
        for (pack in iconPacks) {
            RowDivider()
            SettingsRow(
                title = pack.label,
                subtitle = pack.packageName,
                trailing = if (
                    settings.iconStyle == IconStyle.PACK &&
                    settings.iconPackPackage == pack.packageName
                ) {
                    { SelectedPill() }
                } else {
                    null
                },
                onClick = {
                    onEdit { it.withIconStyle(IconStyle.PACK, pack.packageName) }
                },
            )
        }
        if (iconPacks.isEmpty()) {
            RowDivider()
            SettingsRow(
                title = stringResource(R.string.settings_icon_no_packs),
            )
        }
    }
}
