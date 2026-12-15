// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.net.Uri
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.FloatingNavReserve
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.components.swipeTabs
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.data.db.MediaEntity
import app.nagisumi.core.media.data.prefs.Settings
import app.nagisumi.feed.R
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.flowOf

private const val LIKED = 0
private const val PLAYLISTS = 1
private const val HISTORY = 2
private const val SEARCH = 3
private const val WATCH_LATER = 4
private const val FOLDERS = 5

@Composable
internal fun LibraryScreen(
    model: FeedModel,
    onOpen: (FeedSpec, Long) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onDuplicates: () -> Unit,
) {
    val repo = model.library
    val haptics = rememberHaptics()
    var segment by rememberSaveable { mutableIntStateOf(LIKED) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTags by rememberSaveable { mutableStateOf(longArrayOf()) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var clearHistory by rememberSaveable { mutableStateOf(false) }
    val privacy by model.privacy.collectAsStateWithLifecycle()
    val showHidden = showHiddenItems(model)
    var requestHidden by remember { mutableStateOf(false) }
    var openHiddenAfterPin by remember { mutableStateOf(false) }
    val title = stringResource(R.string.feed_library)
    val preferences by model.settings.collectAsStateWithLifecycle(Settings())
    val folderOnly by model.folderFilter.collectAsStateWithLifecycle()
    val labels = listOf(
        R.string.feed_liked,
        R.string.feed_playlists,
        R.string.feed_history,
        R.string.feed_search,
        R.string.feed_watch_later,
        R.string.feed_folders,
    )
    val state = rememberLazyGridState()
    val collapsed by state.collapsedState()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        FloatingNavReserve

    fun select(section: Int) {
        haptics.tick()
        segment = section
        state.requestScrollToItem(0)
    }

    val search = remember(query, selectedTags) { FeedSpec.Search(query, selectedTags.toList()) }
    val source = when (segment) {
        LIKED -> FeedSpec.Liked
        HISTORY -> FeedSpec.History
        SEARCH -> search
        WATCH_LATER -> FeedSpec.WatchLater
        FOLDERS -> FeedSpec.Saved(preferences.savedNewestFirst, preferences.savedFolder, folderOnly)
        else -> null
    }
    val offered = key(source, showHidden) {
        val flow = remember(repo, source, showHidden) {
            source?.let { model.items(it, showHidden) } ?: flowOf(emptyList())
        }
        flow.collectAsStateWithLifecycle(null).value
    }
    val media = if (source?.onlyUnwatched == true) offered.orEmpty().unwatchedClips()
        else offered.orEmpty()
    val playlists = key(showHidden) {
        remember(repo, showHidden) { repo.playlists(showHidden) }
            .collectAsStateWithLifecycle(emptyList()).value
    }

    GlassScreen(title, collapsed, actions = {
        if (privacy?.hasPin == true) GlassIconButton(
            if (showHidden) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
            stringResource(if (showHidden) R.string.feed_conceal else R.string.feed_reveal),
            onClick = {
                if (showHidden) model.revealHidden(false)
                else {
                    openHiddenAfterPin = false
                    requestHidden = true
                }
            },
        )
    }) { modifier ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = state,
            modifier = modifier.swipeTabs(labels.size, segment, ::select),
            contentPadding = PaddingValues(
                start = NgSpace.m,
                end = NgSpace.m,
                bottom = bottom,
            ),
            horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
            verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
        ) {
            full { LargeTitle(title, horizontalPadding = NgSpace.s) }
            full {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(bottom = NgSpace.l),
                    horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
                ) {
                    labels.forEachIndexed { index, label ->
                        GlassPill(
                            stringResource(label),
                            selected = index == segment,
                            onClick = { select(index) },
                        )
                    }
                }
            }
            if (privacy?.hasPin == true) full {
                SettingsRow(
                    title = stringResource(R.string.feed_hidden_items),
                    subtitle = stringResource(
                        if (showHidden) R.string.feed_hidden_revealed
                        else R.string.feed_hidden_locked,
                    ),
                    icon = Icons.Outlined.VisibilityOff,
                    onClick = {
                        if (showHidden) onOpen(FeedSpec.Hidden, -1)
                        else {
                            openHiddenAfterPin = true
                            requestHidden = true
                        }
                    },
                )
            }
            full {
                SettingsRow(
                    title = stringResource(R.string.feed_duplicates),
                    icon = Icons.Outlined.ContentCopy,
                    onClick = onDuplicates,
                )
            }
            when (segment) {
                LIKED -> {
                    if (offered?.isEmpty() == true) full {
                        EmptyState(
                            Icons.Outlined.FavoriteBorder,
                            stringResource(R.string.feed_no_likes),
                            stringResource(R.string.feed_no_likes_body),
                        )
                    }
                    thumbs(media) { onOpen(FeedSpec.Liked, it) }
                }
                PLAYLISTS -> {
                    full {
                        SettingsRow(
                            stringResource(R.string.feed_new_playlist),
                            icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
                            onClick = { creating = true },
                        )
                    }
                    items(playlists, key = { "playlist-${it.id}" }, span = { GridItemSpan(3) }) {
                        SettingsRow(
                            title = it.name,
                            subtitle = pluralStringResource(
                                R.plurals.feed_items,
                                it.count,
                                it.count,
                            ),
                            icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                            onClick = { onOpenPlaylist(it.id) },
                        )
                    }
                }
                HISTORY -> {
                    if (offered?.isEmpty() == true) full {
                        EmptyState(
                            Icons.Outlined.History,
                            stringResource(R.string.feed_no_history),
                            stringResource(R.string.feed_no_history_body),
                        )
                    }
                    if (media.isNotEmpty()) full {
                        SettingsRow(
                            stringResource(R.string.feed_clear_history),
                            icon = Icons.Outlined.DeleteSweep,
                            onClick = { clearHistory = true },
                        )
                    }
                    items(media, key = { "history-${it.id}" }, span = { GridItemSpan(3) }) { item ->
                        MediaListRow(
                            item,
                            DateUtils.getRelativeTimeSpanString(item.lastWatchedAt).toString(),
                            onOpen = { onOpen(FeedSpec.History, item.id) },
                        )
                    }
                }
                WATCH_LATER -> {
                    if (offered?.isEmpty() == true) full {
                        Text(stringResource(R.string.feed_watch_later_empty),
                            Modifier.padding(NgSpace.l), color = NgColors.TextSecondary)
                    }
                    items(media, key = { "saved-${it.id}" }, span = { GridItemSpan(3) }) { clip ->
                        MediaListRow(clip, clip.relativePath, onOpen = {
                            onOpen(FeedSpec.WatchLater, clip.id)
                        }, trailing = {
                            GlassIconButton(
                                Icons.Outlined.Delete,
                                stringResource(R.string.feed_watch_later_remove),
                                onClick = { model.toggleWatchLater(clip) },
                            )
                        })
                    }
                }
                FOLDERS -> {
                    full {
                        Row(horizontalArrangement = Arrangement.spacedBy(NgSpace.s)) {
                            SavedFolderChooser(model, preferences.savedFolder)
                            GlassPill(
                                stringResource(R.string.feed_unwatched),
                                selected = folderOnly,
                                onClick = { model.setUnwatched(false, !folderOnly) },
                            )
                        }
                    }
                    if (offered != null && media.isEmpty()) full {
                        Text(stringResource(if (folderOnly) R.string.feed_no_unwatched
                            else R.string.feed_no_videos), Modifier.padding(NgSpace.l))
                    }
                    thumbs(media) { id -> source?.let { onOpen(it, id) } }
                }
                SEARCH -> {
                    full {
                        SearchControls(
                            model,
                            query,
                            onQuery = { query = it },
                            selectedTags,
                            onTags = { selectedTags = it },
                            showHidden = showHidden,
                        )
                    }
                    if (offered?.isEmpty() == true && (query.isNotBlank() ||
                            selectedTags.isNotEmpty())
                    ) full {
                        Text(
                            stringResource(R.string.feed_no_matches),
                            Modifier.padding(NgSpace.l),
                            color = NgColors.TextSecondary,
                        )
                    }
                    thumbs(media) { onOpen(search, it) }
                }
            }
        }
    }

    if (requestHidden) PinPrompt(
        R.string.feed_reveal,
        model::verifyPin,
        onAccepted = {
            model.revealHidden(true)
            if (openHiddenAfterPin) onOpen(FeedSpec.Hidden, -1)
        },
        onDismiss = { requestHidden = false },
    )
    if (creating) PlaylistNameDialog(
        title = R.string.feed_new_playlist,
        initial = "",
        action = R.string.feed_create,
        onSubmit = { name -> model.update { repo.createPlaylist(name) } },
        onDismiss = { creating = false },
    )
    if (clearHistory) LibraryConfirmation(
        title = R.string.feed_clear_history_question,
        body = R.string.feed_clear_history_body,
        action = R.string.feed_clear,
        onConfirm = { model.update { repo.clearHistory() } },
        onDismiss = { clearHistory = false },
    )
}

private fun LazyGridScope.full(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

private fun LazyGridScope.thumbs(items: List<MediaEntity>, onOpen: (Long) -> Unit) {
    items(items, key = { it.id }) { item ->
        MediaThumbnail(
            item,
            Modifier.aspectRatio(9f / 16f).clip(NgRadius.Small).clickable { onOpen(item.id) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchControls(
    model: FeedModel,
    query: String,
    onQuery: (String) -> Unit,
    selectedTags: LongArray,
    onTags: (LongArray) -> Unit,
    showHidden: Boolean,
) {
    val tags = key(showHidden) {
        remember(model, showHidden) { model.library.tagCounts(showHidden) }
            .collectAsStateWithLifecycle(emptyList()).value
    }
    val haptics = rememberHaptics()
    Column(
        Modifier.padding(bottom = NgSpace.l),
        verticalArrangement = Arrangement.spacedBy(NgSpace.m),
    ) {
        OutlinedTextField(
            query,
            onQuery,
            placeholder = { Text(stringResource(R.string.feed_search_prompt)) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true,
            shape = NgRadius.Pill,
            modifier = Modifier.fillMaxWidth(),
        )
        if (tags.isNotEmpty()) FlowRow(
            horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
            verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
        ) {
            tags.forEach { tag ->
                val selected = tag.id in selectedTags
                GlassPill(
                    stringResource(R.string.feed_tag_count, tag.name, tag.count),
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        onTags(
                            if (selected) selectedTags.filterNot { it == tag.id }.toLongArray()
                            else selectedTags + tag.id,
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun LibraryFeed(model: FeedModel, spec: FeedSpec, startId: Long, onBack: () -> Unit) {
    val preferences by model.settings.collectAsStateWithLifecycle(Settings())
    val showHidden = showHiddenItems(model)
    val playlist = (spec as? FeedSpec.Playlist)?.let { source ->
        val flow = remember(model, source) { model.library.playlist(source.id) }
        flow.collectAsStateWithLifecycle(null).value
    }
    val title = playlist?.name ?: stringResource(
        when (spec) {
            FeedSpec.Liked -> R.string.feed_liked
            FeedSpec.History -> R.string.feed_history
            FeedSpec.WatchLater -> R.string.feed_watch_later
            is FeedSpec.Saved -> if (spec.unwatched) R.string.feed_unwatched else R.string.feed_folders
            FeedSpec.Hidden -> R.string.feed_hidden_items
            is FeedSpec.Playlist -> R.string.feed_playlist
            is FeedSpec.Search -> R.string.feed_search
            else -> R.string.feed_library
        },
    )
    key(showHidden) {
        FeedContent(
            model,
            spec,
            preferences,
            emptyContent = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        Icons.Outlined.VideoLibrary,
                        stringResource(R.string.feed_no_library_items),
                        stringResource(R.string.feed_no_library_items_body),
                    )
                }
            },
            header = {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(NgSpace.m),
                    horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassIconButton(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        stringResource(R.string.feed_back),
                        onBack,
                    )
                    Text(
                        title,
                        Modifier.weight(1f).chromeGlass(NgRadius.Pill).padding(
                            horizontal = NgSpace.m,
                            vertical = NgSpace.s,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PlaybackMenu(model, preferences)
                }
            },
            startId = startId,
            showHidden = showHidden,
        )
    }
}

@Composable
internal fun MediaListRow(
    item: MediaEntity,
    subtitle: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = {
            MediaThumbnail(
                item,
                Modifier.size(NgSpace.xxl + NgSpace.m, NgSpace.xxl * 2).clip(NgRadius.Small),
            )
        },
        trailingContent = trailing,
        modifier = modifier.clip(NgRadius.Card).clickable(onClick = onOpen),
        colors = ListItemDefaults.colors(containerColor = NgColors.Surface),
    )
}

@Composable
internal fun MediaThumbnail(item: MediaEntity, modifier: Modifier) {
    AsyncImage(
        model = Uri.parse(item.thumbUri ?: item.localUri ?: item.uri),
        contentDescription = item.name,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(NgColors.SurfaceHigh),
    )
}

@Composable
internal fun PlaylistNameDialog(
    title: Int,
    initial: String,
    action: Int,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            OutlinedTextField(
                name,
                { name = it },
                label = { Text(stringResource(R.string.feed_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSubmit(name.trim())
                    onDismiss()
                },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(action)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

@Composable
internal fun LibraryConfirmation(
    title: Int,
    body: Int,
    action: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) { Text(stringResource(action), color = NgColors.Danger) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
