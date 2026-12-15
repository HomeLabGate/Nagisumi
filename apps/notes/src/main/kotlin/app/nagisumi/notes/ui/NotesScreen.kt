// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.ui

import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.LocalHazeState
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.files.FileNode
import app.nagisumi.core.files.NodeKind
import app.nagisumi.notes.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val NotesButtonSize = NgSpace.xxl + NgSpace.s

@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onOpen: (FileNode) -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val root by viewModel.root.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val promptFolder by viewModel.promptFolder.collectAsStateWithLifecycle()
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var creating by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.notes_title)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    val pickFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                if (!viewModel.selectFolder(uri)) {
                    Toast.makeText(
                        context,
                        R.string.notes_folder_failed,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }
    LaunchedEffect(promptFolder) {
        if (promptFolder) {
            viewModel.folderPickerLaunched()
            pickFolder.launch(null)
        }
    }

    val index by produceState<NotesSearchIndex?>(null, notes) {
        value = notes?.let { source -> withContext(Dispatchers.Default) { NotesSearchIndex(source) } }
    }
    val needle = query.trim().lowercase()
    val filtered by produceState<NoteFilterResult?>(null, index, needle) {
        value = index?.let { source ->
            withContext(Dispatchers.Default) { NoteFilterResult(needle, source.find(needle)) }
        }
    }
    val shown = if (notes == null) null else filtered?.rows
    val currentResults = filtered?.query == needle
    val rootKey = root?.key
    LaunchedEffect(shown, currentResults, rootKey) {
        val anchor = viewModel.returnAnchor ?: return@LaunchedEffect
        if (shown == null || !currentResults) return@LaunchedEffect
        viewModel.returnAnchor = null
        if (anchor.query == needle && anchor.rootKey == rootKey) {
            val headerCount = if (searching) 4 else 3
            listState.requestScrollToItem(
                noteAnchorIndex(shown.map { noteRowKey(it.first.key) }, anchor, headerCount),
                anchor.offset,
            )
        }
    }
    fun openNote(node: FileNode) {
        if (!currentResults) return
        val first = listState.firstVisibleItemIndex
        val key = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == first }?.key as? String
        viewModel.returnAnchor = NoteListAnchor(
            key?.takeIf { it.startsWith(NOTE_ROW_PREFIX) },
            first,
            listState.firstVisibleItemScrollOffset,
            needle,
            rootKey,
        )
        onOpen(node)
    }
    val rootName = root?.name ?: stringResource(R.string.notes_app_folder)

    GlassScreen(
        title = title,
        collapsed = collapsed,
        actions = {
            val haze = LocalHazeState.current
            GlassIconButton(
                icon = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.notes_search),
                onClick = {
                    searching = !searching
                    query = ""
                    viewModel.returnAnchor = null
                    listState.requestScrollToItem(0)
                },
                size = NotesButtonSize,
                hazeState = haze,
            )
            GlassIconButton(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.notes_new),
                onClick = { creating = true },
                size = NotesButtonSize,
                hazeState = haze,
            )
        },
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    NgSpace.xxl,
            ),
        ) {
            item {
                LargeTitle(
                    title = title,
                    subtitle = stringResource(R.string.notes_subtitle, rootName),
                )
            }
            if (searching) {
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            viewModel.returnAnchor = null
                            listState.requestScrollToItem(0)
                        },
                        singleLine = true,
                        shape = NgRadius.Pill,
                        placeholder = { Text(stringResource(R.string.notes_search_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NgSpace.l, vertical = NgSpace.s),
                    )
                }
            }
            item {
                SectionCard {
                    SettingsRow(
                        title = if (root?.kind == NodeKind.SAF) {
                            stringResource(R.string.notes_folder_custom, rootName)
                        } else {
                            stringResource(R.string.notes_folder_choose)
                        },
                        subtitle = if (root?.kind == NodeKind.SAF) {
                            stringResource(R.string.notes_folder_custom_summary)
                        } else {
                            stringResource(R.string.notes_folder_default_summary)
                        },
                        icon = Icons.Outlined.FolderOpen,
                        onClick = { pickFolder.launch(null) },
                    )
                }
            }
            when {
                shown == null -> Unit
                shown.isEmpty() && currentResults -> item("notes-empty") {
                    EmptyState(
                        icon = Icons.AutoMirrored.Outlined.Notes,
                        title = stringResource(if (needle.isEmpty()) R.string.notes_empty_title else R.string.notes_no_matches),
                        body = stringResource(if (needle.isEmpty()) R.string.notes_empty_body else R.string.notes_no_matches_body),
                    )
                }

                shown.isNotEmpty() -> {
                    item("notes-count") {
                        Text(
                            pluralStringResource(R.plurals.notes_count, shown.size, shown.size).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = NgColors.TextTertiary,
                            modifier = Modifier.padding(
                                start = NgSpace.l + NgSpace.l, end = NgSpace.l,
                                top = NgSpace.s, bottom = NgSpace.s,
                            ),
                        )
                    }
                    itemsIndexed(shown, key = { _, (node, _) -> noteRowKey(node.key) }) { i, (node, folder) ->
                        val radius = NgRadius.Large.topStart
                        val zero = CornerSize(0.dp)
                        val top = if (i == 0) radius else zero
                        val bottom = if (i == shown.lastIndex) radius else zero
                        val subtitle = listOfNotNull(
                            folder.ifEmpty { null },
                            if (node.modified > 0) DateUtils.getRelativeTimeSpanString(node.modified).toString() else null,
                            node.extension,
                        ).joinToString(" · ")
                        SettingsRow(
                            title = node.name.substringBeforeLast('.'),
                            subtitle = subtitle,
                            icon = Icons.Outlined.Description,
                            enabled = currentResults,
                            modifier = Modifier.padding(horizontal = NgSpace.l)
                                .clip(RoundedCornerShape(top, top, bottom, bottom))
                                .background(NgColors.Surface),
                            onClick = { openNote(node) },
                        )
                    }
                }
            }
            item {
                SectionCard {
                    SettingsRow(
                        title = stringResource(R.string.about_title),
                        subtitle = stringResource(R.string.about_summary),
                        icon = Icons.Outlined.Info,
                        onClick = onAbout,
                    )
                }
            }
        }
    }

    if (creating) {
        val defaultTitle = stringResource(R.string.notes_untitled)
        var noteTitle by rememberSaveable { mutableStateOf(defaultTitle) }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text(stringResource(R.string.notes_new_title)) },
            text = {
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    singleLine = true,
                    placeholder = { Text(defaultTitle) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val node = viewModel.createNote(noteTitle)
                            creating = false
                            if (node == null) {
                                Toast.makeText(
                                    context,
                                    R.string.notes_create_failed,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                onOpen(node)
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.notes_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { creating = false }) {
                    Text(stringResource(R.string.notes_cancel))
                }
            },
            containerColor = NgColors.SurfaceHigh,
            titleContentColor = NgColors.TextPrimary,
            textContentColor = NgColors.TextPrimary,
        )
    }
}

private const val NOTE_ROW_PREFIX = "fude-note:"
private fun noteRowKey(key: String): String = NOTE_ROW_PREFIX + key
private data class NoteFilterResult(val query: String, val rows: List<Pair<FileNode, String>>)
