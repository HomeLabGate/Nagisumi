// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.common.AppIcon
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.SearchRanker

/** The Simple Home picker never launches anything; it proposes a slot assignment. */
@Composable
internal fun SimpleDockPicker(
    slot: Int,
    apps: List<AppEntry>,
    dock: List<AppKey?>,
    iconLoader: IconLoader,
    enabled: Boolean,
    onPick: (AppKey) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable(slot) { mutableStateOf("") }
    val results = remember(query, apps) {
        if (query.isBlank()) apps else SearchRanker.rank(query, apps)
    }
    GlassSheet(onDismiss = onDismiss) {
        Text(
            stringResource(R.string.dock_choose_slot, slot + 1),
            style = NgType.title.copy(color = NgColors.TextPrimary),
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.search_hint)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        if (results.isEmpty()) Text(stringResource(R.string.dock_no_matches))
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(results, key = { it.key.serialize() }) { app ->
                val source = dock.indexOf(app.key)
                val status = when {
                    source == slot -> stringResource(R.string.dock_pinned_here)
                    source >= 0 -> stringResource(R.string.dock_pinned_slot, source + 1)
                    else -> null
                }
                SettingsRow(
                    title = app.label,
                    subtitle = status,
                    enabled = enabled && source != slot,
                    onClick = { onPick(app.key) },
                    trailing = { AppIcon(app.key, iconLoader, size = 36.dp) },
                )
            }
        }
    }
}
