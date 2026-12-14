// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.apps

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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

/**
 * Settings → Apps: available suite apps with install state, version and
 * size for this device's ABI. Install downloads, verifies and hands the
 * APK to PackageInstaller, one app at a time.
 */
@Composable
fun SuiteAppsScreen(viewModel: SuiteAppsViewModel, onBack: () -> Unit) {
    // Opening this screen is the tap that fetches the catalog.
    LaunchedEffect(viewModel) { viewModel.ensureCatalog() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.suite_apps_title)
    val context = LocalContext.current
    var permissionRow by remember {
        mutableStateOf<SuiteAppRow?>(null)
    }

    fun requestInstall(row: SuiteAppRow) {
        if (context.packageManager.canRequestPackageInstalls()) {
            viewModel.install(row)
        } else {
            permissionRow = row
        }
    }

    GlassScreen(title = title, collapsed = collapsed, onBack = onBack) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            item { LargeTitle(title = title) }
            item {
                SectionCard {
                    SettingsRow(
                        title = stringResource(R.string.suite_apps_refresh),
                        subtitle = stringResource(R.string.suite_apps_refresh_summary),
                        trailing = {
                            if (state.loading) {
                                CircularProgressIndicator(color = NgColors.TextSecondary)
                            } else {
                                GlassPill(
                                    text = stringResource(R.string.suite_apps_refresh_action),
                                    selected = true,
                                    onClick = viewModel::refresh,
                                )
                            }
                        },
                    )
                }
            }
            val error = state.error
            if (error != null && state.rows.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.CloudOff,
                        title = stringResource(
                            if (error == SuiteCatalogError.NO_RELEASE) {
                                R.string.suite_apps_error_no_release
                            } else {
                                R.string.suite_apps_error_unreachable
                            },
                        ),
                        body = stringResource(R.string.suite_apps_error_body),
                        action = {
                            GlassPill(
                                text = stringResource(R.string.suite_apps_try_again),
                                selected = true,
                                onClick = viewModel::refresh,
                            )
                        },
                    )
                }
            } else if (state.rows.isNotEmpty()) {
                item {
                    SectionCard(title = stringResource(R.string.suite_apps_section)) {
                        state.rows.forEachIndexed { index, row ->
                            if (index > 0) RowDivider()
                            SuiteAppRowContent(
                                row = row,
                                progress = state.installs[row.app.id],
                                onInstall = { requestInstall(row) },
                            )
                        }
                    }
                }
            }
            item { AdvancedTokenSection(state.hasToken, viewModel::saveToken) }
        }
    }

    if (permissionRow != null) {
        AlertDialog(
            onDismissRequest = { permissionRow = null },
            title = { Text(stringResource(R.string.suite_apps_permission_title)) },
            text = { Text(stringResource(R.string.suite_apps_permission_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        permissionRow = null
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
                TextButton(onClick = { permissionRow = null }) {
                    Text(stringResource(R.string.suite_apps_permission_cancel))
                }
            },
        )
    }
}

@Composable
private fun SuiteAppRowContent(
    row: SuiteAppRow,
    progress: SuiteInstallProgress?,
    onInstall: () -> Unit,
) {
    val context = LocalContext.current
    val size = row.asset?.let { Formatter.formatShortFileSize(context, it.sizeBytes) }
    val failure = (progress as? SuiteInstallProgress.Failed)?.reason
    val details = listOfNotNull(
        row.app.summary.ifBlank { null },
        stringResource(R.string.suite_apps_version, row.app.versionName),
        size,
        failure,
    ).joinToString(" · ")
    SettingsRow(
        title = row.app.name,
        subtitle = details,
        icon = Icons.Outlined.Apps,
        trailing = {
            GlassPill(
                text = if (progress != null) {
                    installProgressLabel(progress, row.app.versionName)
                } else when (row.state) {
                    SuiteInstallState.NOT_INSTALLED ->
                        stringResource(R.string.suite_apps_install)
                    SuiteInstallState.INSTALLED -> stringResource(
                        R.string.suite_apps_installed,
                        row.installed?.versionName ?: row.app.versionName,
                    )
                    SuiteInstallState.UPDATE_AVAILABLE ->
                        stringResource(R.string.suite_apps_update)
                },
                selected = canStartInstall(row, progress),
                onClick = onInstall,
            )
        },
    )
}

/** Read-only jobs use the same status wording in Apps and Settings. */
@Composable
internal fun installProgressLabel(progress: SuiteInstallProgress, version: String): String =
    when (progress) {
        SuiteInstallProgress.Queued -> stringResource(R.string.suite_apps_queued)
        is SuiteInstallProgress.Downloading -> progress.percent?.let {
            stringResource(R.string.suite_apps_downloading, it)
        } ?: stringResource(R.string.suite_apps_downloading_unknown)
        SuiteInstallProgress.Verifying -> stringResource(R.string.suite_apps_verifying)
        SuiteInstallProgress.WaitingForUser -> stringResource(R.string.suite_apps_waiting)
        SuiteInstallProgress.Installed -> stringResource(R.string.suite_apps_installed, version)
        is SuiteInstallProgress.Failed -> stringResource(R.string.suite_apps_retry)
    }

/** Optional GitHub token for the private-repo phase, hidden until asked for. */
@Composable
private fun AdvancedTokenSection(hasToken: Boolean, onSaveToken: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    // An unsaved credential should not be written into a saved-instance bundle.
    var token by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun dismissEditor() {
        token = ""
        focus.clearFocus(force = true)
        keyboard?.hide()
    }
    fun save() {
        if (token.isBlank()) return
        onSaveToken(token)
        dismissEditor()
    }
    SectionCard(title = stringResource(R.string.suite_apps_advanced)) {
        SettingsRow(
            title = stringResource(R.string.suite_apps_token),
            subtitle = stringResource(
                if (hasToken) {
                    R.string.suite_apps_token_saved
                } else {
                    R.string.suite_apps_token_summary
                },
            ),
            onClick = {
                if (expanded) dismissEditor()
                expanded = !expanded
            },
        )
        if (expanded) {
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text(stringResource(R.string.suite_apps_token_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password, imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NgSpace.l, vertical = NgSpace.s),
            )
            SettingsRow(
                title = stringResource(R.string.suite_apps_token_save),
                trailing = {
                    GlassPill(
                        text = stringResource(R.string.suite_apps_token_save_action),
                        selected = token.isNotBlank(),
                        onClick = ::save,
                    )
                },
            )
            if (hasToken) {
                RowDivider()
                SettingsRow(
                    title = stringResource(R.string.suite_apps_token_clear),
                    onClick = {
                        onSaveToken("")
                        dismissEditor()
                    },
                )
            }
        }
    }
}
