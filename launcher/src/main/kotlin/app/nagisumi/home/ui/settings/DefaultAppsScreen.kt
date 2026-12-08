// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.RowDivider
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.home.data.RoleChoice
import app.nagisumi.launcher.core.AppRole

/**
 * Settings → Default apps: every role with the app currently serving it.
 * Tapping a role lists the installed handlers; picking one stores it as the
 * user's choice, and "Automatic" hands the role back to the resolver
 * (suite app when installed, else the best system handler).
 */
@Composable
fun DefaultAppsScreen(
    choices: List<RoleChoice>,
    userChoices: Map<AppRole, String>,
    onPick: (AppRole, String?) -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.default_apps_title)
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }

    GlassScreen(title = title, collapsed = collapsed, onBack = onBack) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            item { LargeTitle(title = title) }
            item {
                SectionCard {
                    choices.forEachIndexed { index, choice ->
                        if (index > 0) RowDivider()
                        val chosenLabel = choice.candidates
                            .firstOrNull { it.packageName == choice.chosen }?.label
                            ?: choice.chosen
                            ?: stringResource(R.string.default_apps_none)
                        SettingsRow(
                            title = stringResource(roleTitleRes(choice.role)),
                            subtitle = chosenLabel,
                            onClick = {
                                expandedKey = if (expandedKey == choice.role.key) {
                                    null
                                } else {
                                    choice.role.key
                                }
                            },
                        )
                        if (expandedKey == choice.role.key) {
                            RowDivider()
                            SettingsRow(
                                title = stringResource(R.string.default_apps_automatic),
                                subtitle = stringResource(R.string.default_apps_automatic_summary),
                                trailing = if (userChoices[choice.role] == null) {
                                    { SelectedPill() }
                                } else {
                                    null
                                },
                                onClick = { onPick(choice.role, null) },
                            )
                            for (candidate in choice.candidates) {
                                RowDivider()
                                SettingsRow(
                                    title = candidate.label,
                                    subtitle = candidate.packageName,
                                    trailing = if (userChoices[choice.role] ==
                                        candidate.packageName
                                    ) {
                                        { SelectedPill() }
                                    } else {
                                        null
                                    },
                                    onClick = { onPick(choice.role, candidate.packageName) },
                                )
                            }
                            if (choice.candidates.isEmpty()) {
                                RowDivider()
                                SettingsRow(
                                    title = stringResource(R.string.default_apps_no_handlers),
                                )
                            }
                        }
                    }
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

private fun roleTitleRes(role: AppRole): Int = when (role) {
    AppRole.FILES -> R.string.role_files
    AppRole.MUSIC -> R.string.role_music
    AppRole.GALLERY -> R.string.role_gallery
    AppRole.PLAYER -> R.string.role_player
    AppRole.NOTES -> R.string.role_notes
    AppRole.OFFICE -> R.string.role_office
    AppRole.FEED -> R.string.role_feed
    AppRole.NEARBY -> R.string.role_nearby
}
