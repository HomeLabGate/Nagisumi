// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.common.AppIconSize
import app.nagisumi.home.ui.drawer.AppCell
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.LauncherSettings
import app.nagisumi.launcher.core.SIMPLE_HOME_FOLDER_NAME_LIMIT
import app.nagisumi.launcher.core.SimpleHomeFolder
import app.nagisumi.launcher.core.VisibleSimpleHomeFolder
import app.nagisumi.launcher.core.withSimpleHomeFolder
import app.nagisumi.launcher.core.withoutSimpleHomeFolder
import java.util.UUID

/** Editor uses this sentinel; saved ids are generated UUIDs. */
private const val NEW_SIMPLE_HOME_FOLDER = ""

private val FolderAppCellWidth = 64.dp

@Composable
internal fun SimpleHomeFolderCell(
    folder: VisibleSimpleHomeFolder,
    showLabel: Boolean,
    onOpen: () -> Unit,
) {
    val label = pluralStringResource(
        R.plurals.simple_home_folder_label,
        folder.apps.size,
        folder.folder.name,
        folder.apps.size,
    )
    Column(
        modifier = Modifier
            .semantics(mergeDescendants = true) { contentDescription = label }
            .clickable(role = Role.Button, onClick = onOpen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
    ) {
        Box(
            Modifier.size(AppIconSize)
                .clip(NgRadius.Small)
                .background(NgColors.ChromeSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Folder, contentDescription = null, tint = NgColors.TextPrimary)
        }
        if (showLabel) {
            BasicText(
                text = folder.folder.name,
                style = NgType.label.copy(color = NgColors.TextPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
internal fun SimpleHomeOpenFolder(
    visibleFolder: VisibleSimpleHomeFolder,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    GlassSheet(onDismiss = onDismiss) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = visibleFolder.folder.name,
                style = NgType.title.copy(color = NgColors.TextPrimary),
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            TextButton(onClick = onEdit) { Text(stringResource(R.string.simple_home_folder_edit)) }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(FolderAppCellWidth),
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(NgSpace.l),
            contentPadding = PaddingValues(vertical = NgSpace.l),
        ) {
            items(visibleFolder.apps, key = { it.key.serialize() }) { app ->
                // Launch from this dialog without reusing its local coordinates as screen bounds.
                AppCell(app, iconLoader, { key, _ -> onLaunch(key, null) }, onLongPress = null)
            }
        }
    }
}

@Composable
internal fun SimpleHomeFolderManager(
    folders: List<SimpleHomeFolder>,
    onEdit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    GlassSheet(onDismiss = onDismiss) {
        SettingsRow(
            title = stringResource(R.string.simple_home_folder_new),
            onClick = { onEdit(NEW_SIMPLE_HOME_FOLDER) },
        )
        if (folders.isEmpty()) {
            Text(
                text = stringResource(R.string.simple_home_folder_empty),
                modifier = Modifier.padding(NgSpace.l),
            )
        } else {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(folders, key = { it.id }) { folder ->
                    SettingsRow(title = folder.name, onClick = { onEdit(folder.id) })
                }
            }
        }
    }
}

@Composable
internal fun SimpleHomeFolderEditor(
    folderId: String,
    folders: List<SimpleHomeFolder>,
    visibleApps: List<AppEntry>,
    onEdit: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val existing = folders.firstOrNull { it.id == folderId }
    val isNew = folderId == NEW_SIMPLE_HOME_FOLDER
    val blockedKeys = remember(folders, folderId) {
        folders.filterNot { it.id == folderId }.flatMap { it.members }.toSet()
    }
    val candidates = remember(visibleApps, blockedKeys) {
        visibleApps.filterNot { it.key in blockedKeys }
    }
    var name by rememberSaveable(folderId) { mutableStateOf(existing?.name.orEmpty()) }
    var selected by rememberSaveable(folderId) {
        mutableStateOf(ArrayList(existing?.members.orEmpty().map(AppKey::serialize)))
    }
    var deletePrompt by rememberSaveable(folderId) { mutableStateOf(false) }
    val editable = remember(candidates) { candidates.map(AppEntry::key).toSet() }
    val selection = remember(selected) { selected.mapNotNull(AppKey::parse).toSet() }

    if (deletePrompt && existing != null) {
        AlertDialog(
            onDismissRequest = { deletePrompt = false },
            title = { Text(stringResource(R.string.simple_home_folder_delete)) },
            text = { Text(stringResource(R.string.simple_home_folder_delete_help)) },
            confirmButton = {
                TextButton(onClick = {
                    onEdit { it.withoutSimpleHomeFolder(folderId) }
                    onDismiss()
                }) { Text(stringResource(R.string.simple_home_folder_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deletePrompt = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isNew) R.string.simple_home_folder_new else R.string.simple_home_folder_edit,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(NgSpace.s)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.simple_home_folder_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = name.trim().length > SIMPLE_HOME_FOLDER_NAME_LIMIT,
                    supportingText = if (name.trim().length > SIMPLE_HOME_FOLDER_NAME_LIMIT) {
                        {
                            Text(stringResource(
                                R.string.simple_home_folder_name_hint,
                                SIMPLE_HOME_FOLDER_NAME_LIMIT,
                            ))
                        }
                    } else null,
                )
                if (candidates.isEmpty()) {
                    Text(stringResource(R.string.simple_home_folder_no_apps))
                } else {
                    LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 240.dp)) {
                        items(candidates, key = { it.key.serialize() }) { app ->
                            val checked = app.key in selection
                            val label = if (app.isWorkProfile) {
                                stringResource(R.string.simple_home_folder_work_app, app.label)
                            } else {
                                app.label
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { enabled ->
                                            val key = app.key.serialize()
                                            selected = ArrayList(
                                                if (enabled) selected + key else selected - key,
                                            )
                                        },
                                    )
                                    .padding(NgSpace.s),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(start = NgSpace.s),
                                )
                            }
                        }
                    }
                }
                if (existing != null) {
                    TextButton(onClick = { deletePrompt = true }) {
                        Text(stringResource(R.string.simple_home_folder_delete))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.trim().length in 1..SIMPLE_HOME_FOLDER_NAME_LIMIT &&
                    (existing != null || isNew && editable.any { it in selection }),
                onClick = {
                    val id = existing?.id ?: UUID.randomUUID().toString()
                    val label = name.trim()
                    onEdit { it.withSimpleHomeFolder(id, label, editable, selection) }
                    onDismiss()
                },
            ) { Text(stringResource(R.string.simple_home_folder_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
