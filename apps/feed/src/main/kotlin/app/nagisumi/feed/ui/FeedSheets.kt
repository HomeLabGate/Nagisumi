// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.net.Uri
import android.text.format.DateUtils
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.core.text.Tags
import app.nagisumi.core.media.data.db.MediaEntity
import app.nagisumi.core.media.data.db.isVideo
import app.nagisumi.feed.R
import kotlinx.coroutines.launch

@Composable
internal fun PlaylistSheet(model: FeedModel, item: MediaEntity, onDismiss: () -> Unit) {
    val repo = model.library
    val showHidden = showHiddenItems(model)
    val playlists by remember(repo, showHidden) { repo.playlists(showHidden) }
        .collectAsStateWithLifecycle(emptyList())
    val membership by remember(repo, item.id) { repo.membership(item.id) }
        .collectAsStateWithLifecycle(emptyList())
    var name by rememberSaveable(item.id) { mutableStateOf("") }
    GlassSheet(onDismiss) {
        SheetTitle(R.string.feed_save_playlist)
        Row(
            horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                name,
                { name = it },
                placeholder = { Text(stringResource(R.string.feed_new_playlist)) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = NgRadius.Card,
            )
            GlassIconButton(
                Icons.Outlined.Add,
                stringResource(R.string.feed_create_playlist),
                onClick = {
                    val title = name.trim()
                    if (title.isNotEmpty()) {
                        name = ""
                        model.update { repo.addToPlaylist(repo.createPlaylist(title), item.id) }
                    }
                },
            )
        }
        LazyColumn(Modifier.heightIn(max = NgSpace.xxl * 10)) {
            items(playlists, key = { it.id }) { playlist ->
                val included = playlist.id in membership
                SettingsRow(
                    title = playlist.name,
                    subtitle = pluralStringResource(
                        R.plurals.feed_items,
                        playlist.count,
                        playlist.count,
                    ),
                    icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                    onClick = {
                        model.update {
                            if (included) repo.removeFromPlaylist(playlist.id, item.id)
                            else repo.addToPlaylist(playlist.id, item.id)
                        }
                    },
                    trailing = if (included) ({ Icon(Icons.Outlined.Check, null) }) else null,
                )
            }
        }
        if (playlists.isEmpty()) Text(
            stringResource(R.string.feed_no_playlists),
            Modifier.padding(vertical = NgSpace.m),
            color = NgColors.TextSecondary,
        )
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NotesSheet(model: FeedModel, item: MediaEntity, onDismiss: () -> Unit) {
    val repo = model.library
    val current by remember(repo, item.id) { repo.tagsFor(item.id) }
        .collectAsStateWithLifecycle(null)
    val showHidden = showHiddenItems(model)
    val tags by remember(repo, showHidden) { repo.tagCounts(showHidden) }
        .collectAsStateWithLifecycle(emptyList())
    var note by rememberSaveable(item.id) { mutableStateOf(item.note) }
    var tagText by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(current) {
        if (tagText == null) current?.let { tagText = Tags.format(it.map { tag -> tag.name }) }
    }

    GlassSheet(onDismiss) { close ->
        SheetTitle(R.string.feed_notes)
        Column(verticalArrangement = Arrangement.spacedBy(NgSpace.m)) {
            OutlinedTextField(
                note,
                { note = it },
                label = { Text(stringResource(R.string.feed_description)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = NgRadius.Card,
            )
            OutlinedTextField(
                tagText.orEmpty(),
                { tagText = it },
                label = { Text(stringResource(R.string.feed_tags)) },
                modifier = Modifier.fillMaxWidth(),
                shape = NgRadius.Card,
            )
            val currentNames = Tags.parse(tagText.orEmpty()).toSet()
            val suggestions = tags.filterNot { it.name in currentNames }.take(12)
            if (suggestions.isNotEmpty()) FlowRow(
                horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
                verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
            ) {
                suggestions.forEach { tag ->
                    GlassPill(
                        "#${tag.name}",
                        selected = false,
                        onClick = {
                            tagText = (tagText.orEmpty().trimEnd() + " #${tag.name}").trim()
                        },
                    )
                }
            }
            Button(
                onClick = {
                    val description = note
                    val input = tagText.orEmpty()
                    model.update { repo.saveNoteAndTags(item.id, description, input) }
                    close()
                },
                enabled = tagText != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.feed_save)) }
        }
    }
}

@Composable
internal fun InfoSheet(model: FeedModel, item: MediaEntity, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmTrash by rememberSaveable { mutableStateOf(false) }
    val local = Uri.parse(item.uri).scheme in listOf("content", "file")
    val privacy by model.privacy.collectAsStateWithLifecycle()
    GlassSheet(onDismiss) {
        SheetTitle(R.string.feed_info)
        InfoLine(R.string.feed_name, item.name)
        InfoLine(R.string.feed_folder, item.relativePath.ifBlank { "/" })
        InfoLine(R.string.feed_type, item.mime)
        InfoLine(R.string.feed_size, Formatter.formatFileSize(context, item.size))
        if (item.isVideo) InfoLine(
            R.string.feed_duration,
            DateUtils.formatElapsedTime(item.durationMs / 1000),
        )
        if (item.width > 0) InfoLine(
            R.string.feed_resolution,
            stringResource(R.string.feed_pixel_size, item.width, item.height),
        )
        InfoLine(
            R.string.feed_modified,
            DateUtils.getRelativeTimeSpanString(item.dateModified).toString(),
        )
        InfoLine(
            R.string.feed_indexed,
            DateUtils.getRelativeTimeSpanString(item.dateAdded).toString(),
        )
        if (item.watchCount > 0) InfoLine(
            R.string.feed_watched,
            DateUtils.getRelativeTimeSpanString(item.lastWatchedAt).toString(),
        )
        if (item.isVideo) SettingsRow(
            title = stringResource(R.string.feed_open_player),
            icon = Icons.Outlined.Movie,
            onClick = { scope.launch { openMedia(context, model, item, share = false) } },
        )
        if (privacy?.hasPin == true || item.hidden) SettingsRow(
            title = stringResource(if (item.hidden) R.string.feed_unhide else R.string.feed_hide),
            icon = if (item.hidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
            onClick = {
                model.update { model.library.setHidden(item.id, !item.hidden) }
                onDismiss()
            },
        )
        if (local) SettingsRow(
            title = stringResource(R.string.feed_move_to_trash),
            icon = Icons.Outlined.Delete,
            onClick = { confirmTrash = true },
        )
    }
    if (confirmTrash) AlertDialog(
        onDismissRequest = { confirmTrash = false },
        title = { Text(stringResource(R.string.feed_trash_confirm, item.name)) },
        text = { Text(stringResource(R.string.feed_trash_help)) },
        confirmButton = {
            TextButton(onClick = {
                confirmTrash = false
                scope.launch {
                    val moved = model.library.deleteFile(item)
                    if (moved) onDismiss()
                    else Toast.makeText(context, R.string.feed_trash_error, Toast.LENGTH_SHORT)
                        .show()
                }
            }) { Text(stringResource(R.string.feed_move_to_trash), color = NgColors.Danger) }
        },
        dismissButton = {
            TextButton(onClick = { confirmTrash = false }) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
internal fun FeedTrashSheet(model: FeedModel, onDismiss: () -> Unit) {
    val entries by remember(model) { model.trash.entries() }
        .collectAsStateWithLifecycle(emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    GlassSheet(onDismiss) {
        SheetTitle(R.string.feed_trash)
        if (entries.isEmpty()) Text(stringResource(R.string.feed_trash_empty))
        LazyColumn(Modifier.heightIn(max = NgSpace.xxl * 10)) {
            items(entries, key = { it.id }) { entry ->
                SettingsRow(
                    title = entry.name,
                    icon = Icons.Outlined.RestoreFromTrash,
                    subtitle = stringResource(R.string.feed_restore),
                    onClick = {
                        scope.launch {
                            if (!model.trash.restore(entry)) {
                                Toast.makeText(
                                    context,
                                    R.string.feed_restore_error,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun InfoLine(label: Int, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = NgSpace.s),
        horizontalArrangement = Arrangement.spacedBy(NgSpace.m),
    ) {
        Text(stringResource(label), Modifier.weight(1f), color = NgColors.TextSecondary)
        Text(value, Modifier.weight(2f))
    }
}

@Composable
private fun SheetTitle(label: Int) {
    Text(
        stringResource(label),
        Modifier.padding(bottom = NgSpace.m),
        style = MaterialTheme.typography.titleLarge,
    )
}
