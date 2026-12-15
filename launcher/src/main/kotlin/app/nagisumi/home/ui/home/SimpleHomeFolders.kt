// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.common.AppIcon
import app.nagisumi.home.ui.common.AppIconSize
import app.nagisumi.home.ui.drawer.AppListRow
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.SIMPLE_HOME_FOLDER_NAME_LIMIT
import app.nagisumi.launcher.core.SimpleHomeFolder
import app.nagisumi.launcher.core.VisibleSimpleHomeFolder

@Composable
internal fun SimpleHomeFolderCell(
    entry: VisibleSimpleHomeFolder,
    showLabel: Boolean,
    iconLoader: IconLoader,
    onOpen: () -> Unit,
) {
    val name = entry.folder.name
    val spoken = pluralStringResource(R.plurals.simple_folder_a11y, entry.apps.size, name, entry.apps.size)
    Column(
        Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }
            .clickable(role = Role.Button, onClick = onOpen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
    ) {
        Box(
            Modifier.size(AppIconSize).clip(NgRadius.Small).background(NgColors.ChromeSurface),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(NgSpace.xs)) {
                entry.apps.take(4).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(NgSpace.xs)) {
                        row.forEach { app -> AppIcon(app.key, iconLoader, size = 18.dp) }
                    }
                }
            }
        }
        if (showLabel) {
            Text(
                name,
                style = NgType.label.copy(color = NgColors.TextPrimary),
                modifier = Modifier.clearAndSetSemantics {},
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SimpleHomeOpenFolder(
    entry: VisibleSimpleHomeFolder,
    iconLoader: IconLoader,
    onLaunch: ((AppKey, Rect?) -> Unit)?,
    onEdit: () -> Unit,
    onMove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val close by rememberUpdatedState(onDismiss)
    val focus = remember { FocusRequester() }
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val duplicateNames = remember(entry.apps) { entry.apps.groupingBy { it.label }.eachCount() }
    val reducedMotion = NgMotion.rememberReduced()
    val name = entry.folder.name
    BackHandler(onBack = close)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxSheetHeight = maxHeight * 0.85f
        Box(
            Modifier.fillMaxSize()
                .background(NgColors.Background.copy(alpha = 0.55f))
                .clearAndSetSemantics {}
                .clickable(interactionSource = null, indication = null, onClick = close),
        )
        // Stay in the Home window: opening a folder should not attach a second Compose root.
        AnimatedVisibility(
            visibleState = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reducedMotion) EnterTransition.None
                else slideInVertically { height -> height } + fadeIn(),
        ) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxSheetHeight)
                    .clip(NgRadius.Sheet)
                    .background(NgColors.SurfaceHigh)
                    // Prevent taps on unoccupied sheet space reaching the scrim.
                    .pointerInput(Unit) {
                        awaitPointerEventScope { while (true) awaitPointerEvent() }
                    }
                    .semantics {
                        paneTitle = name
                        isTraversalGroup = true
                    }
                    .focusProperties { onExit = { cancelFocusChange() } }
                    .focusGroup()
                    .navigationBarsPadding()
                    .padding(horizontal = NgSpace.screenH, vertical = NgSpace.s),
            ) {
                Row(
                    Modifier.fillMaxWidth().pointerInput(Unit) {
                        val threshold = NgSpace.xxl.toPx()
                        var displacement = 0f
                        detectVerticalDragGestures(
                            onDragStart = { displacement = 0f },
                            onDragEnd = { if (displacement >= threshold) close() },
                        ) { _, amount -> displacement += amount }
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        name,
                        style = NgType.title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = close, modifier = Modifier.focusRequester(focus)) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(android.R.string.cancel),
                        )
                    }
                }
                LaunchedEffect(Unit) { focus.requestFocus() }
                Row {
                    TextButton(onClick = onEdit) {
                        Text(stringResource(R.string.simple_folder_edit))
                    }
                    if (onMove != null) {
                        TextButton(onClick = onMove) {
                            Text(stringResource(R.string.simple_folder_move_tile))
                        }
                    }
                }
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(entry.apps, key = { it.key.serialize() }) { app ->
                        val profile = if ((duplicateNames[app.label] ?: 0) > 1) {
                            folderProfile(app)
                        } else null
                        if (onLaunch == null) {
                            Text(app.label, modifier = Modifier.padding(NgSpace.m))
                        } else {
                            AppListRow(
                                app, iconLoader, { key, _ -> onLaunch(key, null) },
                                onLongPress = null, secondaryLabel = profile,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SimpleHomeFolderEditor(
    existing: SimpleHomeFolder?,
    seed: AppKey?,
    apps: List<AppEntry>,
    onSave: (String, Set<AppKey>, List<AppKey>, Set<AppKey>) -> Unit,
    onDissolve: () -> Unit,
    onDismiss: () -> Unit,
) {
    val formKey = existing?.id ?: seed?.serialize()
    var name by rememberSaveable(formKey) { mutableStateOf(existing?.name.orEmpty()) }
    var ids by rememberSaveable(formKey) {
        mutableStateOf(ArrayList((existing?.members ?: listOfNotNull(seed)).map(AppKey::serialize)))
    }
    var hide by rememberSaveable(formKey) { mutableStateOf(arrayListOf<String>()) }
    var choosing by rememberSaveable(formKey) { mutableStateOf(existing == null) }
    var confirming by rememberSaveable(formKey) { mutableStateOf(false) }
    val edited = remember(apps) { apps.map(AppEntry::key).toSet() }
    val selected = remember(ids) { ids.mapNotNull(AppKey::parse) }
    val selectedVisible = selected.filter(edited::contains)
    val byKey = remember(apps) { apps.associateBy(AppEntry::key) }
    val focus = remember { FocusRequester() }
    val valid = name.trim().length in 1..SIMPLE_HOME_FOLDER_NAME_LIMIT &&
        name.none(Char::isISOControl)
    fun shift(key: AppKey, offset: Int) {
        val id = key.serialize()
        val adjacent = selectedVisible.getOrNull(selectedVisible.indexOf(key) + offset)
            ?.serialize() ?: return
        val from = ids.indexOf(id)
        val to = ids.indexOf(adjacent)
        ids = ArrayList(ids).apply { this[from] = adjacent; this[to] = id }
    }

    GlassSheet(onDismiss = onDismiss) {
        Text(
            stringResource(if (existing == null) R.string.simple_folder_new else R.string.simple_folder_edit),
            style = NgType.title,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.simple_folder_name)) },
            isError = name.trim().length > SIMPLE_HOME_FOLDER_NAME_LIMIT,
            supportingText = {
                Text(stringResource(R.string.simple_folder_limit, SIMPLE_HOME_FOLDER_NAME_LIMIT))
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            singleLine = true,
        )
        LaunchedEffect(Unit) { focus.requestFocus() }
        if (existing != null) {
            TextButton(onClick = { choosing = !choosing }) {
                Text(stringResource(if (choosing) R.string.simple_folder_members
                else R.string.simple_folder_add_members))
            }
        }
        LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 300.dp)) {
            if (choosing) {
                items(apps, key = { it.key.serialize() }) { app ->
                    val id = app.key.serialize()
                    val checked = id in ids
                    Row(
                        Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) { value ->
                            ids = ArrayList(if (value) ids + id else ids - id)
                        }.padding(horizontal = NgSpace.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked, onCheckedChange = null)
                        Column(Modifier.padding(NgSpace.s)) {
                            Text(app.label)
                            Text(folderProfile(app), style = NgType.caption)
                        }
                    }
                }
            } else {
                items(selectedVisible, key = AppKey::serialize) { key ->
                    val app = byKey[key] ?: return@items
                    val id = key.serialize()
                    val index = selectedVisible.indexOf(key)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(folderProfile(app), style = NgType.caption)
                        }
                        IconButton(onClick = { shift(key, -1) }, enabled = index > 0) {
                            Icon(Icons.Outlined.KeyboardArrowUp,
                                stringResource(R.string.simple_folder_earlier, app.label))
                        }
                        IconButton(onClick = { shift(key, 1) }, enabled = index < selectedVisible.lastIndex) {
                            Icon(Icons.Outlined.KeyboardArrowDown,
                                stringResource(R.string.simple_folder_later, app.label))
                        }
                        IconButton(onClick = {
                            hide = ArrayList(if (id in hide) hide - id else hide + id)
                        }) {
                            Icon(
                                Icons.Outlined.VisibilityOff,
                                stringResource(if (id in hide) R.string.simple_folder_keep
                                else R.string.simple_folder_hide, app.label),
                            )
                        }
                        IconButton(onClick = { ids = ArrayList(ids - id); hide = ArrayList(hide - id) }) {
                            Icon(Icons.Outlined.Close,
                                stringResource(R.string.simple_folder_move_out, app.label))
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(NgSpace.xs)) {
            if (existing != null) {
                TextButton(onClick = { confirming = true }) {
                    Text(stringResource(R.string.simple_folder_dissolve))
                }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
            TextButton(
                enabled = valid && (existing != null || selectedVisible.size >= 2),
                onClick = { onSave(name, edited, selected, hide.mapNotNull(AppKey::parse).toSet()) },
            ) { Text(stringResource(R.string.simple_folder_save)) }
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.simple_folder_dissolve)) },
            text = { Text(stringResource(R.string.simple_folder_dissolve_help)) },
            confirmButton = {
                TextButton(onClick = onDissolve) {
                    Text(stringResource(R.string.simple_folder_dissolve))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun folderProfile(app: AppEntry): String = stringResource(
    if (app.isWorkProfile) R.string.simple_search_work_profile else R.string.simple_search_personal_profile,
)
