// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatTextdirectionLToR
import androidx.compose.material.icons.outlined.FormatTextdirectionRToL
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.SegmentedToggle
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.notes.NotesApp
import app.nagisumi.notes.R
import app.nagisumi.notes.notes.MdEdit
import app.nagisumi.notes.notes.NoteText
import app.nagisumi.notes.notes.VaultNote
import kotlinx.coroutines.launch

private val EditorButtonSize = NgSpace.xxl + NgSpace.s

@Composable
fun NoteEditorRoute(uri: Uri, onBack: () -> Unit, onOpenNote: (Uri) -> Unit = {}) {
    val application = LocalContext.current.applicationContext as NotesApp
    val editorViewModel: NoteEditorViewModel = viewModel(key = uri.toString()) {
        NoteEditorViewModel(application.container.notes, application.container.scope, uri)
    }
    NoteEditorScreen(viewModel = editorViewModel, onBack = onBack, onOpenNote = onOpenNote)
}

/** Markdown/plain-text editor with live preview and autosave. */
@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onBack: () -> Unit,
    onOpenNote: (Uri) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fileName = viewModel.file?.name ?: stringResource(R.string.notes_title)
    val saveFailureMessage = stringResource(R.string.editor_save_failed, fileName)
    val rtl = when (viewModel.direction) {
        NoteEditorViewModel.RTL -> true
        NoteEditorViewModel.LTR -> false
        else -> NoteText.isRtl(viewModel.value.text)
    }
    val textDirection = when (viewModel.direction) {
        NoteEditorViewModel.RTL -> TextDirection.Rtl
        NoteEditorViewModel.LTR -> TextDirection.Ltr
        else -> TextDirection.Content
    }

    var closing by remember(viewModel) { mutableStateOf(false) }
    var saveFailed by remember(viewModel) { mutableStateOf(false) }
    var targetChoices by remember(viewModel) { mutableStateOf<List<VaultNote>?>(null) }
    var missingTarget by remember(viewModel) { mutableStateOf<String?>(null) }
    var resolving by remember(viewModel) { mutableStateOf(false) }
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    var matchingNotes by remember(viewModel) { mutableStateOf<List<VaultNote>?>(null) }
    LaunchedEffect(viewModel, selectedTag) {
        val tag = selectedTag ?: return@LaunchedEffect
        matchingNotes = viewModel.findTaggedNotes(tag)
    }

    fun follow(noteId: String) {
        scope.launch {
            if (viewModel.save() && !viewModel.dirty) onOpenNote(Uri.parse(noteId))
        }
    }

    fun resolveLink(target: String) {
        if (resolving) return
        resolving = true
        scope.launch {
            try {
                val result = viewModel.link(target)
                when (result.size) {
                    0 -> missingTarget = target
                    1 -> follow(result.single().id)
                    else -> targetChoices = result.sortedBy { it.path.lowercase() }
                }
            } finally {
                resolving = false
            }
        }
    }

    LaunchedEffect(viewModel, viewModel.preview, viewModel.file?.key) {
        if (viewModel.preview) viewModel.refreshLinks()
    }

    fun close() {
        if (closing) return
        closing = true
        scope.launch {
            val success = viewModel.save()
            if (success && !viewModel.dirty) {
                onBack()
            } else {
                closing = false
                saveFailed = !success && !viewModel.conflict
            }
        }
    }

    if (saveFailed) {
        AlertDialog(
            onDismissRequest = { saveFailed = false },
            title = { Text(saveFailureMessage) },
            confirmButton = {
                TextButton(onClick = { saveFailed = false }) {
                    Text(stringResource(R.string.editor_keep_editing))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.discardChanges()
                    onBack()
                }) {
                    Text(stringResource(R.string.editor_discard))
                }
            },
        )
    }

    targetChoices?.let { choices ->
        AlertDialog(
            onDismissRequest = { targetChoices = null },
            title = { Text(stringResource(R.string.editor_link_choose)) },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(
                    Modifier.heightIn(max = NgSpace.xxl * 8),
                ) {
                    items(choices.size) { index ->
                        val note = choices[index]
                        TextButton(onClick = { targetChoices = null; follow(note.id) }) {
                            Text(note.path)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { targetChoices = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
    missingTarget?.let { link ->
        AlertDialog(
            onDismissRequest = { missingTarget = null },
            title = { Text(stringResource(R.string.editor_link_missing)) },
            text = { Text(stringResource(R.string.editor_link_missing_body, link)) },
            confirmButton = {
                TextButton(onClick = { missingTarget = null }) { Text(stringResource(android.R.string.ok)) }
            },
        )
    }

    selectedTag?.let { tag ->
        AlertDialog(
            onDismissRequest = { selectedTag = null },
            title = { Text(stringResource(R.string.editor_tag_results, tag)) },
            text = {
                val matches = matchingNotes
                when {
                    matches == null -> Text(stringResource(R.string.editor_tag_searching))
                    matches.isEmpty() -> Text(stringResource(R.string.editor_tag_empty))
                    else -> androidx.compose.foundation.lazy.LazyColumn(
                        Modifier.heightIn(max = NgSpace.xxl * 8),
                    ) {
                        items(matches.size, key = { matches[it].id }) { index ->
                            val note = matches[index]
                            TextButton(onClick = { selectedTag = null; follow(note.id) }) {
                                Text(note.path)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedTag = null }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }

    BackHandler { close() }
    LaunchedEffect(viewModel, saveFailureMessage) {
        viewModel.saveFailures.collect {
            Toast.makeText(
                context,
                saveFailureMessage,
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(NgColors.Background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = NgSpace.s, vertical = NgSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.editor_back),
                onClick = { close() },
                size = EditorButtonSize,
            )
            Column(Modifier.weight(1f).padding(horizontal = NgSpace.m)) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.titleMedium,
                    color = NgColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        viewModel.saving -> stringResource(R.string.editor_saving)
                        viewModel.dirty -> stringResource(R.string.editor_edited)
                        viewModel.loaded != null -> stringResource(
                            R.string.editor_saved_words,
                            NoteText.words(viewModel.value.text),
                        )

                        else -> ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NgColors.TextSecondary,
                )
            }
            GlassIconButton(
                icon = when (viewModel.direction) {
                    NoteEditorViewModel.RTL -> Icons.Outlined.FormatTextdirectionRToL
                    NoteEditorViewModel.LTR -> Icons.Outlined.FormatTextdirectionLToR
                    else -> Icons.Outlined.Translate
                },
                contentDescription = stringResource(R.string.editor_direction),
                onClick = {
                    val message = when (viewModel.cycleDirection()) {
                        NoteEditorViewModel.RTL -> R.string.editor_direction_rtl
                        NoteEditorViewModel.LTR -> R.string.editor_direction_ltr
                        else -> R.string.editor_direction_auto
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                },
                size = EditorButtonSize,
            )
            Spacer(Modifier.size(NgSpace.s))
            if (viewModel.markdown) {
                SegmentedToggle(
                    options = listOf(
                        stringResource(R.string.editor_edit),
                        stringResource(R.string.editor_preview),
                    ),
                    selected = if (viewModel.preview) 1 else 0,
                    onSelect = { viewModel.setPreviewMode(it == 1) },
                )
            }
            Spacer(Modifier.size(NgSpace.s))
            GlassIconButton(
                icon = Icons.Outlined.Save,
                contentDescription = stringResource(R.string.editor_save),
                onClick = {
                    scope.launch {
                        if (viewModel.save() && !viewModel.dirty) {
                            Toast.makeText(
                                context,
                                R.string.editor_saved,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                size = EditorButtonSize,
                tint = if (viewModel.dirty) NgColors.TextPrimary else NgColors.TextTertiary,
            )
        }
        if (viewModel.conflict && viewModel.dirty) {
            Column(Modifier.fillMaxWidth().padding(horizontal = NgSpace.l, vertical = NgSpace.s)) {
                Text(stringResource(R.string.editor_external_change), color = NgColors.TextPrimary)
                TextButton(
                    enabled = !viewModel.saving,
                    onClick = { scope.launch { viewModel.saveDraftCopy()?.let(onOpenNote) } },
                ) { Text(stringResource(R.string.editor_save_draft_copy)) }
            }
        }
        if (viewModel.saveFailed && viewModel.dirty && !saveFailed) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = NgSpace.l, vertical = NgSpace.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(saveFailureMessage, Modifier.weight(1f), color = NgColors.TextPrimary)
                TextButton(onClick = { scope.launch { viewModel.save() } }, enabled = !viewModel.saving) {
                    Text(stringResource(R.string.editor_retry_save))
                }
            }
        }
        CompositionLocalProvider(
            LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            when {
                viewModel.failed -> EmptyState(
                    icon = Icons.Outlined.Title,
                    title = stringResource(R.string.editor_open_failed_title),
                    body = stringResource(R.string.editor_open_failed),
                    modifier = Modifier.weight(1f),
                )

                viewModel.loaded == null -> Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = NgColors.TextSecondary)
                }

                viewModel.preview -> Box(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                ) {
                    Column(
                        Modifier.padding(horizontal = NgSpace.l, vertical = NgSpace.m)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(NgSpace.m),
                    ) {
                        MarkdownView(
                            text = viewModel.value.text,
                            onWikiLink = ::resolveLink,
                            onTag = if (viewModel.markdown) ({ tag ->
                                matchingNotes = null
                                selectedTag = tag
                            }) else null,
                        )
                        if (viewModel.markdown) {
                            Text(stringResource(R.string.editor_backlinks),
                                style = MaterialTheme.typography.titleSmall)
                            TextButton(
                                enabled = !viewModel.indexing,
                                onClick = { viewModel.refreshLinks(force = true) },
                            ) { Text(stringResource(R.string.editor_refresh_links)) }
                            if (viewModel.backlinks.isEmpty() && !viewModel.indexing) {
                                Text(stringResource(R.string.editor_backlinks_empty),
                                    color = NgColors.TextSecondary)
                            }
                            viewModel.backlinks.forEach { note ->
                                TextButton(onClick = { follow(note.id) }) { Text(note.path) }
                            }
                        }
                    }
                }

                else -> {
                    BasicTextField(
                        value = viewModel.value,
                        onValueChange = viewModel::onValueChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = NgColors.TextPrimary,
                            fontFamily = if (viewModel.markdown) {
                                FontFamily.Default
                            } else {
                                FontFamily.Monospace
                            },
                            textDirection = textDirection,
                        ),
                        cursorBrush = SolidColor(NgColors.Accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = NgSpace.l, vertical = NgSpace.m),
                        decorationBox = { inner ->
                            if (viewModel.value.text.isEmpty()) {
                                Text(
                                    text = stringResource(
                                        if (viewModel.markdown) {
                                            R.string.editor_hint_markdown
                                        } else {
                                            R.string.editor_hint_plain
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = NgColors.TextTertiary,
                                )
                            }
                            inner()
                        },
                    )
                    if (viewModel.markdown) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(NgColors.SurfaceHigh)
                                .horizontalScroll(rememberScrollState())
                                .navigationBarsPadding()
                                .padding(horizontal = NgSpace.xs),
                            horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
                        ) {
                            @Composable
                            fun tool(
                                icon: ImageVector,
                                label: String,
                                edit: () -> MdEdit.Edit,
                            ) = IconButton(onClick = { viewModel.apply(edit()) }) {
                                Icon(icon, label, tint = NgColors.TextPrimary)
                            }

                            val selection = viewModel.value.selection
                            val text = viewModel.value.text
                            tool(Icons.Outlined.Title, stringResource(R.string.tool_heading)) {
                                MdEdit.prefixLines(text, selection.start, selection.end, "## ")
                            }
                            tool(Icons.Outlined.FormatBold, stringResource(R.string.tool_bold)) {
                                MdEdit.wrap(text, selection.start, selection.end, "**")
                            }
                            tool(
                                Icons.Outlined.FormatItalic,
                                stringResource(R.string.tool_italic),
                            ) {
                                MdEdit.wrap(text, selection.start, selection.end, "*")
                            }
                            tool(
                                Icons.Outlined.FormatStrikethrough,
                                stringResource(R.string.tool_strikethrough),
                            ) {
                                MdEdit.wrap(text, selection.start, selection.end, "~~")
                            }
                            tool(
                                Icons.AutoMirrored.Outlined.FormatListBulleted,
                                stringResource(R.string.tool_list),
                            ) {
                                MdEdit.prefixLines(text, selection.start, selection.end, "- ")
                            }
                            tool(Icons.Outlined.CheckBox, stringResource(R.string.tool_task)) {
                                MdEdit.prefixLines(text, selection.start, selection.end, "- [ ] ")
                            }
                            tool(Icons.Outlined.FormatQuote, stringResource(R.string.tool_quote)) {
                                MdEdit.prefixLines(text, selection.start, selection.end, "> ")
                            }
                            tool(Icons.Outlined.Code, stringResource(R.string.tool_code)) {
                                MdEdit.wrap(text, selection.start, selection.end, "`", "code")
                            }
                            tool(Icons.Outlined.Link, stringResource(R.string.tool_link)) {
                                MdEdit.link(text, selection.start, selection.end)
                            }
                            val noteTarget = stringResource(R.string.tool_wiki_target)
                            tool(
                                Icons.Outlined.BookmarkBorder,
                                stringResource(R.string.tool_wiki_link),
                            ) {
                                MdEdit.wikiLink(text, selection.start, selection.end, noteTarget)
                            }
                        }
                    }
                }
            }
        }
    }
}
