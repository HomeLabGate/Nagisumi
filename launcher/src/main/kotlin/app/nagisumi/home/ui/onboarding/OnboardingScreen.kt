// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.onboarding

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.RowDivider
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.home.system.HomeRole
import app.nagisumi.home.ui.apps.SuiteAppsViewModel
import app.nagisumi.home.ui.apps.SuiteInstallState
import app.nagisumi.home.ui.apps.canStartInstall
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.models.PackLabels
import app.nagisumi.voice.models.PackStatus
import app.nagisumi.voice.models.PackStore

/**
 * First-run onboarding: optional Home role, app installs, and voice pack.
 * Moving through setup does not request a role or download anything by itself.
 * Picked apps go through the same install queue as Settings → Apps.
 */
@Composable
fun OnboardingScreen(viewModel: SuiteAppsViewModel, onFinish: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var stepName by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME.name) }
    val step = OnboardingStep.entries.firstOrNull { it.name == stepName }
        ?: OnboardingStep.WELCOME
    LaunchedEffect(step) {
        if (step == OnboardingStep.CHOOSE_APPS) viewModel.ensureCatalog()
    }
    val listState = key(step) { rememberLazyListState() }
    val collapsed by listState.collapsedState()
    var selected by rememberSaveable(
        stateSaver = listSaver(save = { it }, restore = { it }),
    ) { mutableStateOf(emptyList<String>()) }
    var isDefaultHome by remember { mutableStateOf(HomeRole.isHeld(context)) }
    val roleRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { isDefaultHome = HomeRole.isHeld(context) }
    var permissionNeeded by rememberSaveable { mutableStateOf(false) }
    val selectedRows = selectedSuiteRows(state.rows, selected.toSet())
        .filter { canStartInstall(it, state.installs[it.app.id]) }

    fun installSelected() {
        if (selectedRows.isEmpty()) return
        if (context.packageManager.canRequestPackageInstalls()) {
            selectedRows.forEach(viewModel::install)
            selected = emptyList()
            stepName = OnboardingStep.VOICE.name
        } else {
            permissionNeeded = true
        }
    }

    // Optional voice typing step (task 080): the provisional English pack.
    val packStore = remember(context) { PackStore.inFilesDir(context.filesDir) }
    val packStatus by packStore.status.collectAsStateWithLifecycle()
    val voicePack = remember { ModelPacks.find(ModelPacks.DEFAULT_ENGLISH_PACK) }

    fun previous() {
        stepName = step.previous().name
    }
    BackHandler(enabled = step != OnboardingStep.WELCOME) { previous() }

    GlassScreen(
        title = stringResource(R.string.onboarding_title),
        collapsed = collapsed,
        onBack = if (step == OnboardingStep.WELCOME) {
            null
        } else {
            { previous() }
        },
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            when (step) {
                OnboardingStep.WELCOME -> {
                    item {
                        LargeTitle(
                            title = stringResource(R.string.onboarding_welcome_title),
                            subtitle = stringResource(R.string.onboarding_welcome_body),
                        )
                    }
                    item {
                        NavRow(
                            primary = stringResource(R.string.onboarding_continue),
                            onPrimary = { stepName = step.next().name },
                        )
                    }
                }
                OnboardingStep.SET_HOME -> {
                    item {
                        LargeTitle(
                            title = stringResource(R.string.onboarding_home_title),
                            subtitle = stringResource(
                                if (isDefaultHome) {
                                    R.string.onboarding_home_done_body
                                } else {
                                    R.string.onboarding_home_body
                                },
                            ),
                        )
                    }
                    if (!isDefaultHome) {
                        item {
                            SectionCard {
                                SettingsRow(
                                    title = stringResource(R.string.home_prompt_title),
                                    trailing = {
                                        GlassPill(
                                            text = stringResource(R.string.home_prompt_action),
                                            selected = true,
                                            onClick = {
                                                roleRequest.launch(
                                                    HomeRole.requestIntent(context),
                                                )
                                            },
                                        )
                                    },
                                )
                            }
                        }
                    }
                    item {
                        NavRow(
                            primary = stringResource(R.string.onboarding_continue),
                            onPrimary = { stepName = step.next().name },
                        )
                    }
                }
                OnboardingStep.CHOOSE_APPS -> {
                    item {
                        LargeTitle(
                            title = stringResource(R.string.onboarding_apps_title),
                            subtitle = stringResource(R.string.onboarding_apps_body),
                        )
                    }
                    val error = state.error
                    when {
                        (state.loading || !state.checked) &&
                            state.rows.isEmpty() -> item {
                            SectionCard {
                                SettingsRow(
                                    title = stringResource(R.string.onboarding_apps_loading),
                                    trailing = {
                                        CircularProgressIndicator(
                                            color = NgColors.TextSecondary,
                                        )
                                    },
                                )
                            }
                        }
                        error != null && state.rows.isEmpty() -> item {
                            // Offline setup never blocks Continue.
                            EmptyState(
                                icon = Icons.Outlined.CloudOff,
                                title = stringResource(
                                    R.string.onboarding_catalog_unavailable,
                                ),
                                body = stringResource(
                                    R.string.onboarding_catalog_unavailable_body,
                                ),
                                action = {
                                    GlassPill(
                                        text = stringResource(R.string.suite_apps_try_again),
                                        selected = true,
                                        onClick = viewModel::refresh,
                                    )
                                },
                            )
                        }
                        else -> item {
                            SectionCard(title = stringResource(R.string.suite_apps_section)) {
                                state.rows.forEachIndexed { index, row ->
                                    if (index > 0) RowDivider()
                                    val progress = state.installs[row.app.id]
                                    val selectable = canStartInstall(row, progress)
                                    val size = row.asset?.let {
                                        Formatter.formatShortFileSize(context, it.sizeBytes)
                                    }
                                    val installedLabel = if (
                                        row.state == SuiteInstallState.INSTALLED
                                    ) {
                                        stringResource(
                                            R.string.suite_apps_installed,
                                            row.installed?.versionName
                                                ?: row.app.versionName,
                                        )
                                    } else {
                                        null
                                    }
                                    SettingsRow(
                                        title = row.app.name,
                                        subtitle = listOfNotNull(
                                            row.app.summary.ifBlank { null },
                                            size,
                                            installedLabel,
                                        ).joinToString(" · "),
                                        icon = Icons.Outlined.Apps,
                                        enabled = selectable,
                                        onClick = {
                                            selected = toggleOnboardingSelection(
                                                selected.toSet(),
                                                row.app.id,
                                                selectable,
                                            ).toList()
                                        },
                                        trailing = {
                                            Checkbox(
                                                checked = row.app.id in selected,
                                                onCheckedChange = if (selectable) {
                                                    {
                                                        selected = toggleOnboardingSelection(
                                                            selected.toSet(),
                                                            row.app.id,
                                                            true,
                                                        ).toList()
                                                    }
                                                } else {
                                                    null
                                                },
                                                enabled = selectable,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (state.rows.isNotEmpty()) {
                        item {
                            val total = selectedRows.sumOf { it.asset?.sizeBytes ?: 0L }
                            SectionCard {
                                SettingsRow(
                                    title = stringResource(
                                        R.string.onboarding_selected_total,
                                        Formatter.formatShortFileSize(context, total),
                                    ),
                                    subtitle = stringResource(
                                        R.string.onboarding_selected_count,
                                        selectedRows.size,
                                    ),
                                )
                            }
                        }
                    }
                    item {
                        val continueSetup = { stepName = OnboardingStep.VOICE.name }
                        if (selectedRows.isEmpty()) {
                            NavRow(
                                primary = stringResource(R.string.onboarding_continue),
                                onPrimary = continueSetup,
                            )
                        } else {
                            NavRow(
                                primary = stringResource(R.string.onboarding_install_selected),
                                onPrimary = ::installSelected,
                                secondary = stringResource(R.string.onboarding_without_apps),
                                onSecondary = continueSetup,
                            )
                        }
                    }
                }
                OnboardingStep.VOICE -> {
                    item {
                        LargeTitle(
                            title = stringResource(R.string.onboarding_voice_title),
                            subtitle = stringResource(
                                R.string.onboarding_voice_body,
                                voicePack?.let {
                                    Formatter.formatShortFileSize(context, it.downloadBytes)
                                } ?: "",
                            ),
                        )
                    }
                    if (voicePack != null) {
                        item {
                            val status = packStatus[voicePack.id]
                                ?: PackStatus.NotInstalled
                            SectionCard {
                                SettingsRow(
                                    title = PackLabels.title(voicePack),
                                    subtitle = when (status) {
                                        PackStatus.Installed -> stringResource(
                                            R.string.onboarding_voice_installed,
                                        )
                                        is PackStatus.Downloading -> stringResource(
                                            R.string.voice_pack_downloading,
                                            (status.fraction * 100).toInt(),
                                        )
                                        is PackStatus.Failed -> status.message
                                        PackStatus.NotInstalled ->
                                            PackLabels.subtitle(voicePack)
                                    },
                                    trailing = when (status) {
                                        PackStatus.Installed -> null
                                        is PackStatus.Downloading -> {
                                            {
                                                GlassPill(
                                                    text = stringResource(
                                                        R.string.voice_pack_cancel,
                                                    ),
                                                    selected = false,
                                                    onClick = { packStore.cancel(voicePack) },
                                                )
                                            }
                                        }
                                        else -> {
                                            {
                                                GlassPill(
                                                    text = stringResource(
                                                        R.string.onboarding_voice_download,
                                                    ),
                                                    selected = true,
                                                    onClick = { packStore.download(voicePack) },
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    item {
                        NavRow(
                            primary = stringResource(R.string.onboarding_continue),
                            onPrimary = { stepName = step.next().name },
                        )
                    }
                }
                OnboardingStep.DONE -> {
                    item {
                        LargeTitle(
                            title = stringResource(R.string.onboarding_done_title),
                            subtitle = stringResource(R.string.onboarding_done_body),
                        )
                    }
                    item {
                        NavRow(
                            primary = stringResource(R.string.onboarding_finish),
                            onPrimary = onFinish,
                        )
                    }
                }
            }
        }
    }

    if (permissionNeeded) {
        AlertDialog(
            onDismissRequest = { permissionNeeded = false },
            title = { Text(stringResource(R.string.suite_apps_permission_title)) },
            text = { Text(stringResource(R.string.suite_apps_permission_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        permissionNeeded = false
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    },
                ) {
                    Text(stringResource(R.string.suite_apps_permission_open))
                }
            },
            dismissButton = {
                TextButton(onClick = { permissionNeeded = false }) {
                    Text(stringResource(R.string.suite_apps_permission_cancel))
                }
            },
        )
    }
}

/** Wrap the optional secondary action on narrow displays. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NavRow(
    primary: String,
    onPrimary: () -> Unit,
    secondary: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NgSpace.screenH, vertical = NgSpace.m),
        horizontalArrangement = Arrangement.spacedBy(NgSpace.m),
        verticalArrangement = Arrangement.spacedBy(NgSpace.s),
    ) {
        GlassPill(text = primary, selected = true, onClick = onPrimary)
        if (secondary != null && onSecondary != null) {
            GlassPill(text = secondary, selected = false, onClick = onSecondary)
        }
    }
}
