// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.apps

import android.text.format.Formatter
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
 * size for this device's ABI. Installing arrives in the next task.
 */
@Composable
fun SuiteAppsScreen(viewModel: SuiteAppsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.suite_apps_title)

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
                            SuiteAppRowContent(row)
                        }
                    }
                }
            }
            item { AdvancedTokenSection(state.hasToken, viewModel::saveToken) }
        }
    }
}

@Composable
private fun SuiteAppRowContent(row: SuiteAppRow) {
    val context = LocalContext.current
    val size = row.asset?.let { Formatter.formatShortFileSize(context, it.sizeBytes) }
    val details = listOfNotNull(
        row.app.summary.ifBlank { null },
        stringResource(R.string.suite_apps_version, row.app.versionName),
        size,
    ).joinToString(" · ")
    SettingsRow(
        title = row.app.name,
        subtitle = details,
        icon = Icons.Outlined.Apps,
        trailing = {
            GlassPill(
                text = when (row.state) {
                    SuiteInstallState.NOT_INSTALLED ->
                        stringResource(R.string.suite_apps_not_installed)
                    SuiteInstallState.INSTALLED -> stringResource(
                        R.string.suite_apps_installed,
                        row.installed?.versionName ?: row.app.versionName,
                    )
                    SuiteInstallState.UPDATE_AVAILABLE ->
                        stringResource(R.string.suite_apps_update_available)
                },
                selected = row.state == SuiteInstallState.UPDATE_AVAILABLE,
                onClick = {},
            )
        },
    )
}

/** Optional GitHub token for the private-repo phase, hidden until asked for. */
@Composable
private fun AdvancedTokenSection(hasToken: Boolean, onSaveToken: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var token by rememberSaveable { mutableStateOf("") }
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
            onClick = { expanded = !expanded },
        )
        if (expanded) {
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text(stringResource(R.string.suite_apps_token_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NgSpace.l, vertical = NgSpace.s),
            )
            SettingsRow(
                title = stringResource(R.string.suite_apps_token_save),
                trailing = {
                    GlassPill(
                        text = stringResource(R.string.suite_apps_token_save_action),
                        selected = true,
                        onClick = {
                            onSaveToken(token)
                            token = ""
                        },
                    )
                },
            )
            if (hasToken) {
                RowDivider()
                SettingsRow(
                    title = stringResource(R.string.suite_apps_token_clear),
                    onClick = { onSaveToken("") },
                )
            }
        }
    }
}
