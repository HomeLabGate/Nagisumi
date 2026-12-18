// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.data.db.MediaEntity
import app.nagisumi.core.media.data.db.isVideo
import app.nagisumi.feed.R
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal sealed interface FeedSheet {
    val id: Long

    data class Playlists(override val id: Long) : FeedSheet
    data class Notes(override val id: Long) : FeedSheet
    data class Info(override val id: Long) : FeedSheet
}

@OptIn(UnstableApi::class)
@Composable
internal fun FeedPage(
    model: FeedModel,
    item: MediaEntity,
    isCurrent: Boolean,
    videoReady: Boolean,
    playbackError: Boolean,
    player: ExoPlayer,
    bottomReserve: Dp,
    onSheet: (FeedSheet) -> Unit,
    onHold: (Boolean) -> Unit,
    onTouch: (Boolean) -> Unit,
    onRetry: () -> Unit,
) {
    val hold by rememberUpdatedState(onHold)
    val touch by rememberUpdatedState(onTouch)
    val liked by rememberUpdatedState(item.liked)
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val heart = remember { Animatable(0f) }
    var heartAt by remember { mutableStateOf(Offset.Zero) }
    var paused by remember { mutableStateOf(false) }
    fun like(value: Boolean) {
        haptics.confirm()
        model.update { model.library.setLiked(item.id, value) }
    }
    Box(
        Modifier.fillMaxSize().background(NgColors.Background)
            .pointerInput(item.id, isCurrent, playbackError) {
                detectTapGestures(
                    onPress = {
                        if (isCurrent) {
                            touch(true)
                            try {
                                tryAwaitRelease()
                            } finally {
                                touch(false)
                                hold(false)
                            }
                        }
                    },
                    onLongPress = {
                        if (isCurrent && item.isVideo && player.isPlaying) hold(true)
                    },
                    onTap = {
                        if (isCurrent && item.isVideo && !playbackError) {
                            if (player.playWhenReady) player.pause() else player.play()
                            paused = !player.playWhenReady
                        }
                    },
                    onDoubleTap = { position ->
                        if (isCurrent) {
                            heartAt = position
                            if (!liked) like(true) else haptics.tick()
                            scope.launch {
                                heart.snapTo(0.4f)
                                heart.animateTo(1.15f, NgMotion.spring())
                                delay(350)
                                heart.animateTo(0f, NgMotion.gentle())
                            }
                        }
                    },
                )
            },
    ) {
        AsyncImage(
            model = Uri.parse(item.thumbUri ?: item.localUri ?: item.uri),
            contentDescription = item.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        if (item.isVideo && isCurrent) {
            AndroidView(
                factory = { context ->
                    LayoutInflater.from(context).inflate(R.layout.feed_player_view, null)
                        as PlayerView
                },
                update = { it.player = player },
                onRelease = { it.player = null },
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    alpha = if (videoReady) 1f else 0f
                },
            )
        }
        if (isCurrent) {
            val half = with(LocalDensity.current) { (NgSpace.xxl + NgSpace.l).toPx() }
            Icon(
                Icons.Filled.Favorite,
                null,
                tint = NgColors.Like,
                modifier = Modifier
                    .offset {
                        IntOffset((heartAt.x - half).roundToInt(), (heartAt.y - half).roundToInt())
                    }
                    .size(NgSpace.xxl * 3)
                    .graphicsLayer {
                        scaleX = heart.value
                        scaleY = heart.value
                        alpha = heart.value.coerceIn(0f, 1f)
                    },
            )
        }
        if (playbackError) {
            val context = LocalContext.current
            Column(
                Modifier.align(Alignment.Center).chromeGlass(NgRadius.Card).padding(NgSpace.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(NgSpace.s),
            ) {
                Text(stringResource(R.string.feed_playback_error))
                GlassPill(stringResource(R.string.feed_retry_playback), selected = false, onClick = onRetry)
                GlassPill(
                    stringResource(R.string.feed_open_player),
                    selected = false,
                    onClick = { scope.launch { openMedia(context, model, item, share = false) } },
                )
            }
        } else if (isCurrent && paused) Icon(
            Icons.Filled.PlayArrow,
            stringResource(R.string.feed_paused),
            Modifier.align(Alignment.Center).size(NgSpace.xxl * 2)
                .chromeGlass(NgRadius.Pill).padding(NgSpace.m),
            tint = NgColors.TextPrimary,
        )
        Caption(
            model,
            item,
            Modifier.align(Alignment.BottomStart).fillMaxWidth(0.76f)
                .padding(start = NgSpace.l, bottom = bottomReserve + NgSpace.l)
                .chromeGlass(NgRadius.Card).padding(NgSpace.m),
        )
        ActionRail(
            model,
            item,
            onLike = { like(!item.liked) },
            onSheet,
            Modifier.align(Alignment.BottomEnd)
                .padding(end = NgSpace.m, bottom = bottomReserve + NgSpace.l),
        )
    }
}

@Composable
private fun ActionRail(
    model: FeedModel,
    item: MediaEntity,
    onLike: () -> Unit,
    onSheet: (FeedSheet) -> Unit,
    modifier: Modifier,
) {
    val membership by remember(model, item.id) { model.library.membership(item.id) }
        .collectAsStateWithLifecycle(emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val size = NgSpace.xxl + NgSpace.s
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(NgSpace.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlassIconButton(
            if (item.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            stringResource(if (item.liked) R.string.feed_unlike else R.string.feed_like),
            onClick = onLike,
            tint = if (item.liked) NgColors.Like else NgColors.TextPrimary,
            size = size,
            shadow = false,
        )
        val savedIds by model.savedIds.collectAsStateWithLifecycle()
        if (item.isVideo) {
            val saved = item.id in savedIds
            GlassIconButton(
                if (saved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                stringResource(if (saved) R.string.feed_watch_later_remove else R.string.feed_watch_later_save),
                onClick = { haptics.tick(); model.toggleWatchLater(item) },
                size = size,
                shadow = false,
            )
        }
        GlassIconButton(
            if (membership.isNotEmpty()) Icons.AutoMirrored.Outlined.PlaylistPlay
            else Icons.AutoMirrored.Outlined.PlaylistAdd,
            stringResource(R.string.feed_save_playlist),
            onClick = { haptics.tick(); onSheet(FeedSheet.Playlists(item.id)) },
            size = size,
            shadow = false,
        )
        GlassIconButton(
            Icons.Outlined.EditNote,
            stringResource(R.string.feed_notes),
            onClick = { haptics.tick(); onSheet(FeedSheet.Notes(item.id)) },
            size = size,
            shadow = false,
        )
        GlassIconButton(
            Icons.Outlined.Share,
            stringResource(R.string.feed_share),
            onClick = {
                haptics.tick()
                scope.launch { openMedia(context, model, item, share = true) }
            },
            size = size,
            shadow = false,
        )
        GlassIconButton(
            Icons.Outlined.Info,
            stringResource(R.string.feed_info),
            onClick = { haptics.tick(); onSheet(FeedSheet.Info(item.id)) },
            size = size,
            shadow = false,
        )
    }
}

@Composable
private fun Caption(model: FeedModel, item: MediaEntity, modifier: Modifier) {
    val tags by remember(model, item.id) { model.library.tagsFor(item.id) }
        .collectAsStateWithLifecycle(emptyList())
    val date = DateUtils.getRelativeTimeSpanString(item.dateModified).toString()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(NgSpace.xs)) {
        Text(
            item.name,
            style = MaterialTheme.typography.titleSmall,
            color = NgColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            listOfNotNull(item.relativePath.ifBlank { null }, date).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = NgColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.note.isNotBlank()) Text(
            item.note,
            style = MaterialTheme.typography.bodyMedium,
            color = NgColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (tags.isNotEmpty()) Text(
            tags.take(6).joinToString(" ") { "#${it.name}" },
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal suspend fun openMedia(
    context: Context,
    model: FeedModel,
    item: MediaEntity,
    share: Boolean,
) {
    val uri = try {
        withContext(Dispatchers.IO) { model.library.shareUri(item) }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
    if (uri == null) {
        Toast.makeText(context, R.string.feed_file_unavailable, Toast.LENGTH_SHORT).show()
        return
    }
    val intent = if (share) Intent(Intent.ACTION_SEND).apply {
        type = item.mime
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(item.name, uri)
    } else Intent(Intent.ACTION_VIEW).setDataAndType(uri, item.mime)
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    runCatching {
        context.startActivity(Intent.createChooser(intent, null))
    }.onFailure {
        Toast.makeText(context, R.string.feed_open_error, Toast.LENGTH_SHORT).show()
    }
}
