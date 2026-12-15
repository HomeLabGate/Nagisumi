// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.launcher.core.AppEntry

@Composable
internal fun SimpleOrderToolbar(canUndo: Boolean, undo: () -> Unit, cancel: () -> Unit, done: () -> Unit) {
    Row(
        Modifier.padding(vertical = NgSpace.s).fillMaxWidth().heightIn(min = 48.dp)
            .chromeGlass(NgRadius.Pill),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TextButton(onClick = cancel) { Text(stringResource(android.R.string.cancel)) }
        TextButton(onClick = undo, enabled = canUndo) { Text(stringResource(R.string.simple_undo)) }
        TextButton(onClick = done) { Text(stringResource(R.string.simple_edit_done)) }
    }
}

@Composable
internal fun SimpleMoveSheet(editor: SimpleOrderEditor, apps: List<AppEntry>) {
    val selected = editor.selected ?: return
    val name = apps.firstOrNull { it.key == selected }?.label ?: return
    val action = editor.action
    GlassSheet(onDismiss = editor::closeMove) {
        Text(name, style = NgType.title)
        when (action) {
            null -> {
                SettingsRow(
                    stringResource(R.string.simple_move_before),
                    onClick = { editor.choose(MoveAction.Before) },
                )
                SettingsRow(
                    stringResource(R.string.simple_move_after),
                    onClick = { editor.choose(MoveAction.After) },
                )
                SettingsRow(
                    stringResource(R.string.simple_move_page),
                    onClick = { editor.choose(MoveAction.Page) },
                )
            }
            MoveAction.Before, MoveAction.After -> {
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(apps.filterNot { it.key == selected }, key = { it.key.serialize() }) {
                        SettingsRow(
                            title = it.label,
                            subtitle = stringResource(
                                if (it.isWorkProfile) R.string.simple_search_work_profile
                                else R.string.simple_search_personal_profile,
                            ),
                            onClick = { editor.moveNear(it.key, action == MoveAction.After) },
                        )
                    }
                }
            }
            MoveAction.Page -> {
                val count = ((apps.size - 1) / editor.capacity + 1).coerceAtLeast(1)
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(count) { page ->
                        SettingsRow(
                            stringResource(R.string.simple_home_page_count, page + 1, count),
                            onClick = { editor.moveToPage(page) },
                        )
                    }
                }
            }
        }
    }
}
