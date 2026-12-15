// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.text.format.DateUtils
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.data.db.MediaKind
import app.nagisumi.feed.R
import kotlinx.coroutines.flow.map

@Composable
internal fun PlaylistDetailScreen(
    model: FeedModel,
    id: Long,
    onBack: () -> Unit,
    onOpen: (FeedSpec, Long) -> Unit,
) {
    val repo = model.library
    val playlist by remember(repo, id) { repo.playlist(id) }.collectAsStateWithLifecycle(null)
    val showHidden = showHiddenItems(model)
    val unwatched by model.playlistFilter.collectAsStateWithLifecycle()
    val rows = key(showHidden) {
        remember(repo, id, showHidden) {
            repo.playlistItems(id, showHidden).map { items ->
                items.filterNot { it.kind == MediaKind.AUDIO.id }
            }
        }.collectAsStateWithLifecycle(emptyList()).value
    }
    val media = if (unwatched) rows.unwatchedClips() else rows
    val name = playlist?.name ?: stringResource(R.string.feed_playlist)
    val state = rememberLazyListState()
    val collapsed by state.collapsedState()
    val haptics = rememberHaptics()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        NgSpace.xl
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val spec = FeedSpec.Playlist(id, unwatched)

    GlassScreen(name, collapsed, onBack = onBack) { modifier ->
        LazyColumn(
            modifier,
            state = state,
            contentPadding = PaddingValues(
                start = NgSpace.m,
                end = NgSpace.m,
                bottom = bottom,
            ),
            verticalArrangement = Arrangement.spacedBy(NgSpace.s),
        ) {
            item {
                LargeTitle(
                    name,
                    pluralStringResource(R.plurals.feed_items, media.size, media.size),
                    horizontalPadding = NgSpace.s,
                )
            }
            if (playlist != null) item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
                ) {
                    if (media.isNotEmpty()) GlassPill(
                        stringResource(R.string.feed_play),
                        selected = true,
                        icon = Icons.Outlined.PlayArrow,
                        onClick = { media.firstOrNull()?.let { onOpen(spec, it.id) } },
                    )
                    GlassPill(
                        stringResource(R.string.feed_unwatched),
                        selected = unwatched,
                        onClick = { model.setUnwatched(true, !unwatched) },
                    )
                    GlassPill(
                        stringResource(R.string.feed_rename),
                        selected = false,
                        icon = Icons.Outlined.DriveFileRenameOutline,
                        onClick = { renaming = true },
                    )
                    GlassPill(
                        stringResource(R.string.feed_delete),
                        selected = false,
                        icon = Icons.Outlined.Delete,
                        onClick = { deleting = true },
                    )
                }
            }
            if (media.isEmpty()) item {
                EmptyState(
                    Icons.AutoMirrored.Outlined.PlaylistPlay,
                    stringResource(if (unwatched) R.string.feed_no_unwatched
                        else R.string.feed_empty_playlist),
                    if (unwatched) "" else stringResource(R.string.feed_empty_playlist_body),
                )
            }
            itemsIndexed(media, key = { _, item -> item.id }) { index, item ->
                val subtitle = if (item.durationMs > 0) {
                    DateUtils.formatElapsedTime(item.durationMs / 1000)
                } else item.relativePath
                MediaListRow(
                    item,
                    subtitle,
                    onOpen = { onOpen(spec, item.id) },
                    modifier = Modifier.animateItem(),
                    trailing = {
                        Row {
                            IconButton(enabled = !unwatched && index > 0, onClick = {
                                haptics.tick()
                                model.update { repo.moveInPlaylist(id, item.id, -1) }
                            }) {
                                Icon(
                                    Icons.Outlined.KeyboardArrowUp,
                                    stringResource(R.string.feed_move_up),
                                )
                            }
                            IconButton(enabled = !unwatched && index < media.lastIndex, onClick = {
                                haptics.tick()
                                model.update { repo.moveInPlaylist(id, item.id, 1) }
                            }) {
                                Icon(
                                    Icons.Outlined.KeyboardArrowDown,
                                    stringResource(R.string.feed_move_down),
                                )
                            }
                            IconButton(onClick = {
                                haptics.tick()
                                model.update { repo.removeFromPlaylist(id, item.id) }
                            }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    stringResource(R.string.feed_remove_from_playlist),
                                )
                            }
                        }
                    },
                )
            }
        }
    }
    if (renaming) PlaylistNameDialog(
        title = R.string.feed_rename_playlist,
        initial = name,
        action = R.string.feed_save,
        onSubmit = { model.update { repo.renamePlaylist(id, it) } },
        onDismiss = { renaming = false },
    )
    if (deleting) LibraryConfirmation(
        title = R.string.feed_delete_playlist,
        body = R.string.feed_delete_playlist_body,
        action = R.string.feed_delete,
        onConfirm = {
            model.update {
                repo.deletePlaylist(id)
                onBack()
            }
        },
        onDismiss = { deleting = false },
    )
}
