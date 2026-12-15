// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.core.media.data.db.MediaEntity
import app.nagisumi.core.media.data.db.isVideo
import app.nagisumi.core.media.data.prefs.Settings
import app.nagisumi.gallery.R
import coil3.compose.AsyncImage
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PicturesScreen(
    model: GalleryModel,
    onOpen: (Long, Boolean) -> Unit,
    onFolders: () -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by model.settings.collectAsStateWithLifecycle(Settings())
    val sources by model.sources.collectAsStateWithLifecycle(emptyList())
    val newest = settings.picturesNewestFirst
    val media by remember(model, newest) { model.timeline(newest) }
        .collectAsStateWithLifecycle(null)
    val selection by model.selection.collectAsStateWithLifecycle()
    val grid = rememberLazyGridState()
    val collapsed by grid.collapsedState()
    val haptics = rememberHaptics()
    val title = stringResource(R.string.app_name)
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var albumSource by rememberSaveable { mutableStateOf<Long?>(null) }
    var albumPath by rememberSaveable { mutableStateOf("") }
    var chooseAlbum by remember { mutableStateOf(false) }
    var range by rememberSaveable { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf<List<MediaEntity>>(emptyList()) }
    var issue by remember { mutableStateOf<Int?>(null) }
    val album = albumSource?.let { GalleryAlbum(it, albumPath) }
    val albums = remember(media) { media.orEmpty().map(MediaEntity::galleryAlbum).distinct() }
    val visible = remember(media, album) {
        media.orEmpty().filter { album == null || it.galleryAlbum() == album }
    }
    val days = remember(visible) { timelineDays(visible, ZoneId.systemDefault()) }
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val sourceNames = remember(sources) { sources.associate { it.id to it.displayName } }
    val allAlbums = stringResource(R.string.gallery_all_albums)
    fun albumName(key: GalleryAlbum): String? {
        val base = sourceNames[key.sourceId]
        return if (key.path.isNotBlank() && base != null) "$base / ${key.path}"
        else key.path.ifBlank { base.orEmpty() }.takeIf { it.isNotBlank() }
    }

    fun open(item: MediaEntity) {
        if (!item.isVideo) {
            onOpen(item.id, newest)
            return
        }
        scope.launch {
            val readable = withContext(Dispatchers.IO) { galleryCanRead(context, item) }
            if (!readable) {
                issue = R.string.gallery_picture_removed
                return@launch
            }
            val request = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(item.uri), item.mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (!launchGalleryIntent(context, request)) issue = R.string.gallery_no_video_player
        }
    }

    fun share() {
        if (checking || selection.chosen.isEmpty()) return
        val chosen = selection
        checking = true
        scope.launch {
            try {
                val current = model.currentSelectionItems()
                val candidate = withContext(Dispatchers.IO) {
                    reviewTimelineShare(chosen, current) { galleryCanRead(context, it) }
                }
                if (candidate.missing.isNotEmpty()) review = candidate.missing
                else if (candidate.available.isNotEmpty() &&
                    !launchGalleryIntent(context, galleryShareIntent(candidate.available))
                ) issue = R.string.gallery_cannot_share
            } finally {
                checking = false
            }
        }
    }

    BackHandler(enabled = selection.chosen.isNotEmpty() && review.isEmpty() && issue == null) {
        model.clearSelection()
        range = false
    }
    GlassScreen(
        title = title,
        collapsed = collapsed,
        actions = {
            GlassPill(
                stringResource(if (newest) R.string.gallery_newest else R.string.gallery_oldest),
                selected = false,
                icon = Icons.Outlined.SwapVert,
                onClick = {
                    haptics.tick()
                    model.setNewestFirst(!newest)
                },
            )
            IconButton(onClick = onFolders) {
                Icon(Icons.Outlined.FolderOpen, stringResource(R.string.gallery_folders))
            }
            IconButton(onClick = onAbout) {
                Icon(Icons.Outlined.Info, stringResource(R.string.about_title))
            }
        },
    ) { modifier ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(NgSpace.xxl * 3 + NgSpace.l),
            state = grid,
            modifier = modifier,
            contentPadding = PaddingValues(
                start = NgSpace.xs, end = NgSpace.xs, bottom = bottom + NgSpace.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
            verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    val count = media?.size
                    LargeTitle(title, count?.let {
                        pluralStringResource(R.plurals.gallery_pictures, it, it)
                    })
                    if (albums.size > 1 || album != null) {
                        Box {
                            TextButton(onClick = { chooseAlbum = true }) {
                                Text(album?.let(::albumName) ?: allAlbums)
                            }
                            DropdownMenu(expanded = chooseAlbum, onDismissRequest = { chooseAlbum = false }) {
                                DropdownMenuItem(
                                    text = { Text(allAlbums) },
                                    onClick = { albumSource = null; chooseAlbum = false },
                                )
                                albums.forEach { key ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(albumName(key) ?: stringResource(R.string.gallery_album))
                                        },
                                        onClick = {
                                            albumSource = key.sourceId
                                            albumPath = key.path
                                            chooseAlbum = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (selection.chosen.isNotEmpty()) {
                        SelectionActions(
                            count = selection.chosen.size,
                            range = range,
                            checking = checking,
                            onRange = { range = !range },
                            onOpen = {
                                val selectedItem = visible.firstOrNull { it.id == selection.anchor }
                                    ?: visible.firstOrNull { it.id in selection.chosen }
                                if (selectedItem != null) open(selectedItem)
                            },
                            onShare = ::share,
                            onClear = { model.clearSelection(); range = false },
                        )
                    }
                }
            }
            if (media != null && visible.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        Icons.Outlined.Image,
                        stringResource(R.string.gallery_no_pictures),
                        stringResource(R.string.gallery_no_pictures_body),
                    )
                }
            }
            for ((day, entries) in days) {
                item(key = "day:$day", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        day?.format(dateFormat) ?: stringResource(R.string.gallery_unknown_date),
                        Modifier.padding(NgSpace.s).semantics { heading() },
                        style = NgType.title,
                    )
                }
                items(entries, key = { it.id }) { item ->
                    val picked = item.id in selection.chosen
                    Box(
                        Modifier.aspectRatio(1f).clip(NgRadius.Small)
                            .background(NgColors.Surface)
                            .semantics { selected = picked }
                            .combinedClickable(
                                enabled = !checking,
                                onLongClick = {
                                    haptics.tick()
                                    model.toggleSelection(item)
                                },
                                onClick = {
                                    if (selection.chosen.isEmpty()) open(item)
                                    else if (range) {
                                        model.selectRange(visible, item)
                                        range = false
                                    } else model.toggleSelection(item)
                                },
                            ),
                    ) {
                        AsyncImage(
                            model = Uri.parse(item.thumbUri ?: item.uri),
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                        if (item.isVideo) {
                            Icon(
                                Icons.Outlined.PlayCircle, stringResource(R.string.gallery_video),
                                Modifier.align(Alignment.BottomEnd).padding(NgSpace.xs),
                                tint = NgColors.TextPrimary,
                            )
                        }
                        if (picked) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                null,
                                Modifier.align(Alignment.TopEnd).padding(NgSpace.xs),
                                tint = NgColors.TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
    if (review.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { review = emptyList() },
            title = { Text(stringResource(R.string.gallery_review_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(NgSpace.s)) {
                    Text(stringResource(R.string.gallery_review_body))
                    LazyColumn(Modifier.weight(1f, fill = false)) {
                        items(review, key = { it.id }) { Text(it.name) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    model.removeUnavailable(review.map { it.id }.toSet())
                    review = emptyList()
                }) { Text(stringResource(R.string.gallery_remove_unavailable)) }
            },
            dismissButton = {
                TextButton(onClick = { review = emptyList() }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
    issue?.let { message ->
        AlertDialog(
            onDismissRequest = { issue = null },
            text = { Text(stringResource(message)) },
            confirmButton = {
                TextButton(onClick = { issue = null }) { Text(stringResource(android.R.string.ok)) }
            },
        )
    }
}

@Composable
private fun SelectionActions(
    count: Int,
    range: Boolean,
    checking: Boolean,
    onRange: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onClear: () -> Unit,
) {
    Column(Modifier.padding(horizontal = NgSpace.s)) {
        Text(pluralStringResource(R.plurals.gallery_selected, count, count))
        if (range) Text(stringResource(R.string.gallery_range_hint))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(NgSpace.xs)) {
            TextButton(onClick = onRange, enabled = !checking) {
                Text(stringResource(if (range) R.string.gallery_range_cancel else R.string.gallery_range))
            }
            TextButton(onClick = onOpen, enabled = !checking) {
                Text(stringResource(R.string.gallery_preview_selected))
            }
            TextButton(onClick = onShare, enabled = !checking) {
                Text(stringResource(if (checking) R.string.gallery_checking_share else R.string.gallery_share))
            }
            TextButton(onClick = onClear, enabled = !checking) {
                Text(stringResource(R.string.gallery_clear_selection))
            }
        }
    }
}
