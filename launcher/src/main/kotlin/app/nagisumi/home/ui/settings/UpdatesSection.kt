// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.RowDivider
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.home.R
import app.nagisumi.home.ui.apps.SuiteAppRow
import app.nagisumi.home.ui.apps.SuiteAppsViewModel
import app.nagisumi.home.ui.apps.SuiteCatalogError
import app.nagisumi.home.ui.apps.SuiteInstallProgress
import app.nagisumi.home.ui.apps.canStartInstall

/**
 * Settings → Updates. Nothing here touches the network until the user taps
 * Check; updates then queue through the same verified install path as
 * Settings → Apps, launcher self-update included. No background polling.
 */
@Composable
fun UpdatesSection(viewModel: SuiteAppsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var permissionNeeded by remember { mutableStateOf(false) }

    fun requestInstall(action: () -> Unit) {
        if (context.packageManager.canRequestPackageInstalls()) {
            action()
        } else {
            permissionNeeded = true
        }
    }

    SectionCard(title = stringResource(R.string.updates_title)) {
        val updates = state.updates
        SettingsRow(
            title = stringResource(R.string.updates_check),
            subtitle = when {
                state.loading -> stringResource(R.string.updates_checking)
                state.error == SuiteCatalogError.NO_RELEASE ->
                    stringResource(R.string.suite_apps_error_no_release)
                state.error != null ->
                    stringResource(R.string.updates_error)
                !state.checked -> stringResource(R.string.updates_check_summary)
                updates.isEmpty() -> stringResource(R.string.updates_up_to_date)
                else -> stringResource(R.string.updates_available_count, updates.size)
            },
            icon = Icons.Outlined.SystemUpdate,
            trailing = {
                if (state.loading) {
                    CircularProgressIndicator(color = NgColors.TextSecondary)
                } else {
                    GlassPill(
                        text = stringResource(R.string.updates_check_action),
                        selected = true,
                        onClick = viewModel::refresh,
                    )
                }
            },
        )
        if (state.checked && updates.isNotEmpty()) {
            RowDivider()
            SettingsRow(
                title = stringResource(R.string.updates_update_all),
                subtitle = stringResource(R.string.updates_update_all_summary),
                trailing = {
                    GlassPill(
                        text = stringResource(R.string.suite_apps_update),
                        selected = updates.any {
                            canStartInstall(it, state.installs[it.app.id])
                        },
                        onClick = { requestInstall(viewModel::updateAll) },
                    )
                },
            )
            updates.forEach { row ->
                RowDivider()
                UpdateRow(
                    row = row,
                    progress = state.installs[row.app.id],
                    onUpdate = { requestInstall { viewModel.install(row) } },
                )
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

@Composable
private fun UpdateRow(
    row: SuiteAppRow,
    progress: SuiteInstallProgress?,
    onUpdate: () -> Unit,
) {
    val failure = (progress as? SuiteInstallProgress.Failed)?.reason
    val versions = stringResource(
        R.string.updates_versions,
        row.installed?.versionName ?: "?",
        row.app.versionName,
    )
    SettingsRow(
        title = row.app.name,
        subtitle = listOfNotNull(versions, failure).joinToString(" · "),
        trailing = {
            GlassPill(
                text = when (progress) {
                    SuiteInstallProgress.Queued ->
                        stringResource(R.string.suite_apps_queued)
                    is SuiteInstallProgress.Downloading -> progress.percent?.let {
                        stringResource(R.string.suite_apps_downloading, it)
                    } ?: stringResource(R.string.suite_apps_downloading_unknown)
                    SuiteInstallProgress.Verifying ->
                        stringResource(R.string.suite_apps_verifying)
                    SuiteInstallProgress.WaitingForUser ->
                        stringResource(R.string.suite_apps_waiting)
                    SuiteInstallProgress.Installed ->
                        stringResource(R.string.suite_apps_installed, row.app.versionName)
                    is SuiteInstallProgress.Failed ->
                        stringResource(R.string.suite_apps_retry)
                    null -> stringResource(R.string.suite_apps_update)
                },
                selected = canStartInstall(row, progress),
                onClick = onUpdate,
            )
        },
    )
}
