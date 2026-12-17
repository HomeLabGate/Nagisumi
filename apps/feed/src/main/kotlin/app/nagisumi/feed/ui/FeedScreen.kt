// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowDown
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.FloatingNavReserve
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.NgSwitch
import app.nagisumi.core.design.components.SegmentedToggle
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.core.FeedOrder
import app.nagisumi.core.media.core.FeedPos
import app.nagisumi.core.media.data.db.MediaEntity
import app.nagisumi.core.media.data.db.MediaKind
import app.nagisumi.core.media.data.db.isVideo
import app.nagisumi.core.media.data.prefs.Settings
import app.nagisumi.feed.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val feedButtonSize = NgSpace.xxl + NgSpace.s
private val speedOptions = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
private const val HOLD_SPEED = 2f

@Composable
internal fun FeedScreen(model: FeedModel, onFolders: () -> Unit, onAbout: () -> Unit) {
    val tab by model.tab.collectAsStateWithLifecycle()
    val settings by model.settings.collectAsStateWithLifecycle(Settings())
    val current = tab
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val saved = current.mode == 1
    val spec = if (saved) FeedSpec.Saved(settings.savedNewestFirst, settings.savedFolder)
    else FeedSpec.Random(current.seed)
    val showHidden = showHiddenItems(model)
    key(spec, showHidden) {
        FeedContent(
            model,
            spec,
            settings,
            emptyContent = { FeedHomeEmpty(onFolders) },
            navReserve = FloatingNavReserve,
            showHidden = showHidden,
            header = {
                FeedHeader(
                    model,
                    settings,
                    saved,
                    current.mode,
                    onFolders,
                    onAbout,
                )
            },
        )
    }
}

@Composable
private fun FeedHomeEmpty(onFolders: () -> Unit) {
    val title = stringResource(R.string.app_name)
    GlassScreen(title, collapsed = false) { modifier ->
        Column(modifier.padding(top = NgSpace.xxl + NgSpace.l)) {
            LargeTitle(title)
            EmptyState(
                Icons.Outlined.VideoLibrary,
                stringResource(R.string.feed_no_videos),
                stringResource(R.string.feed_no_videos_body),
                action = {
                    GlassPill(
                        stringResource(R.string.feed_add_folder),
                        selected = true,
                        onClick = onFolders,
                    )
                },
            )
        }
    }
}

@Composable
internal fun FeedContent(
    model: FeedModel,
    spec: FeedSpec,
    settings: Settings,
    emptyContent: @Composable () -> Unit,
    header: @Composable () -> Unit,
    startId: Long = -1,
    showHidden: Boolean = false,
    navReserve: Dp = 0.dp,
) {
    val raw by remember(model, spec, showHidden) { model.items(spec, showHidden) }
        .collectAsStateWithLifecycle(null)
    var unwatchedIds by remember(spec, showHidden) { mutableStateOf<Set<Long>?>(null) }
    LaunchedEffect(raw, spec) {
        // Keep the selected clip on screen when its first frame updates history.
        if (spec.onlyUnwatched && unwatchedIds == null) {
            unwatchedIds = raw?.unwatchedClips()?.map { it.id }?.toSet()?.let {
                if (startId > 0) it + startId else it
            }
        }
    }
    val list = remember(raw, unwatchedIds, spec) {
        raw?.let { rows ->
            if (spec.onlyUnwatched) unwatchedIds?.let { ids -> rows.filter { it.id in ids } }
            else rows.filterNot { it.kind == MediaKind.AUDIO.id }
        }
    }
    val byId = remember(list) { list.orEmpty().associateBy { it.id } }
    val seed = (spec as? FeedSpec.Random)?.seed ?: 0L
    var order by remember(spec) { mutableStateOf<List<Long>?>(null) }
    LaunchedEffect(list, spec) {
        val ids = list?.map { it.id } ?: return@LaunchedEffect
        val latest = if (spec is FeedSpec.Random) FeedOrder.shuffle(ids, spec.seed) else ids
        order = order?.let { FeedOrder.merge(it, latest) } ?: latest
    }
    val items = remember(order, byId) { order.orEmpty().mapNotNull(byId::get) }
    val positionKey = spec.positionKey?.takeIf { startId < 0 }
    var position by remember(positionKey) { mutableStateOf<FeedPos?>(null) }
    var loaded by remember(positionKey) { mutableStateOf(positionKey == null) }
    var pushedPosition by rememberSaveable(spec.toString(), startId) {
        mutableStateOf<String?>(null)
    }
    LaunchedEffect(positionKey) {
        if (positionKey != null) {
            position = model.feedState.cached(positionKey) ?: model.feedState.position(positionKey)
            loaded = true
        }
    }
    Box(Modifier.fillMaxSize().background(NgColors.Background)) {
        when {
            order == null || !loaded ->
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            items.isEmpty() -> emptyContent()
            else -> FeedPager(
                model,
                items,
                byId,
                initialPage = {
                    val restored = if (positionKey == null) FeedPos.decode(pushedPosition)
                    else position
                    FeedPos.startIndex(items.map { it.id }, startId, restored, seed)
                },
                onSettled = { id, index ->
                    val saved = FeedPos(seed, id, index)
                    position = saved
                    if (positionKey == null) pushedPosition = saved.encode()
                    else model.update { model.feedState.savePosition(positionKey, saved) }
                },
                settings = settings,
                savedFolders = spec is FeedSpec.Saved,
                navReserve = navReserve,
            )
        }
        header()
    }
}

@Composable
private fun FeedHeader(
    model: FeedModel,
    settings: Settings,
    saved: Boolean,
    mode: Int,
    onFolders: () -> Unit,
    onAbout: () -> Unit,
) {
    val haptics = rememberHaptics()
    Column(
        Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(NgSpace.s),
        verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SegmentedToggle(
                listOf(stringResource(R.string.feed_random), stringResource(R.string.feed_saved)),
                mode,
                onSelect = {
                    haptics.tick()
                    model.setMode(it)
                },
            )
            GlassIconButton(
                if (saved) Icons.Outlined.SwapVert else Icons.Outlined.Shuffle,
                stringResource(
                    when {
                        !saved -> R.string.feed_reshuffle
                        settings.savedNewestFirst -> R.string.feed_newest
                        else -> R.string.feed_oldest
                    },
                ),
                onClick = {
                    haptics.tick()
                    if (saved) model.update {
                        model.preferences.setSavedNewestFirst(!settings.savedNewestFirst)
                    } else model.reshuffle()
                },
                size = feedButtonSize,
                shadow = false,
            )
            Box(Modifier.weight(1f))
            GlassIconButton(
                Icons.Outlined.FolderOpen,
                stringResource(R.string.feed_folders),
                onClick = onFolders,
                size = feedButtonSize,
                shadow = false,
            )
            GlassIconButton(
                Icons.Outlined.Info,
                stringResource(R.string.about_title),
                onClick = onAbout,
                size = feedButtonSize,
                shadow = false,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlaybackMenu(model, settings)
            if (saved) SavedFolderChooser(model, settings.savedFolder)
        }
    }
}

@Composable
internal fun PlaybackMenu(model: FeedModel, settings: Settings) {
    var speedMenu by rememberSaveable { mutableStateOf(false) }
    var playbackMenu by rememberSaveable { mutableStateOf(false) }
    val playbackIcon = when {
        settings.autoScroll -> Icons.Outlined.Autorenew
        settings.loopOne -> Icons.Outlined.RepeatOne
        else -> Icons.Outlined.KeyboardDoubleArrowDown
    }
    Box {
        GlassPill(
            stringResource(R.string.feed_speed, speedLabel(settings.defaultSpeed)),
            selected = false,
            onClick = { speedMenu = true },
        )
        DropdownMenu(speedMenu, { speedMenu = false }) {
            speedOptions.forEach { speed ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feed_speed, speedLabel(speed))) },
                    onClick = {
                        speedMenu = false
                        model.update { model.preferences.setDefaultSpeed(speed) }
                    },
                )
            }
        }
    }
    Box {
        GlassIconButton(
            playbackIcon,
            stringResource(R.string.feed_playback),
            onClick = { playbackMenu = true },
            size = feedButtonSize,
            shadow = false,
        )
        DropdownMenu(playbackMenu, { playbackMenu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.feed_autoscroll)) },
                trailingIcon = {
                    NgSwitch(settings.autoScroll) { enabled ->
                        model.update { model.preferences.setAutoScroll(enabled) }
                    }
                },
                onClick = {
                    model.update { model.preferences.setAutoScroll(!settings.autoScroll) }
                },
            )
            listOf(true, false).forEach { loop ->
                DropdownMenuItem(
                    text = {
                        Text(stringResource(if (loop) R.string.feed_loop else R.string.feed_next))
                    },
                    enabled = !settings.autoScroll,
                    onClick = {
                        playbackMenu = false
                        model.update { model.preferences.setLoopOne(loop) }
                    },
                )
            }
            if (settings.autoScroll) Row(
                Modifier.padding(NgSpace.s),
                horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
            ) {
                listOf(3, 5, 10).forEach { seconds ->
                    GlassPill(
                        stringResource(R.string.feed_photo_seconds, seconds),
                        selected = settings.autoScrollPhotoSeconds == seconds,
                        onClick = {
                            model.update { model.preferences.setAutoScrollPhotoSeconds(seconds) }
                        },
                    )
                }
            }
        }
    }
}

private fun speedLabel(speed: Float): String = speed.toString().removeSuffix(".0")

@OptIn(UnstableApi::class)
@Composable
private fun FeedPager(
    model: FeedModel,
    items: List<MediaEntity>,
    byId: Map<Long, MediaEntity>,
    initialPage: () -> Int,
    onSettled: (Long, Int) -> Unit,
    settings: Settings,
    savedFolders: Boolean,
    navReserve: Dp,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val host = LocalView.current
    val haptics = rememberHaptics()
    val latestItems by rememberUpdatedState(items)
    val preferredSpeed by rememberUpdatedState(settings.defaultSpeed)
    // Restoring by stable ID is necessary because library changes can move an index.
    val pager = remember { PagerState(currentPage = initialPage()) { latestItems.size } }
    val player = remember { ExoPlayer.Builder(context).build() }
    val watchGate = remember(player) { FeedWatchGate() }
    var prepared by remember { mutableStateOf<FeedWatchGate.Load?>(null) }
    var retryNonce by remember { mutableStateOf(0) }
    var renderedId by remember { mutableStateOf<Long?>(null) }
    var endedId by remember { mutableStateOf<Long?>(null) }
    var errorId by remember { mutableStateOf<Long?>(null) }
    var touching by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<FeedSheet?>(null) }
    val active = items.getOrNull(pager.settledPage)

    fun hold(on: Boolean) {
        if (holding == on) return
        holding = on
        player.setPlaybackSpeed(if (on) HOLD_SPEED else preferredSpeed)
        if (on) haptics.longPress()
    }

    DisposableEffect(player, owner) {
        var restorePlay = true
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) endedId = prepared
                    ?.takeIf { it.mediaId == player.currentMediaItem?.mediaId }?.itemId
            }
        }
        val frames = object : AnalyticsListener {
            override fun onRenderedFirstFrame(
                eventTime: AnalyticsListener.EventTime, output: Any, renderTimeMs: Long,
            ) {
                if (watchGate.rendered(eventTime.feedMediaId())) renderedId = prepared?.itemId
            }

            override fun onPlayerError(
                eventTime: AnalyticsListener.EventTime, error: PlaybackException,
            ) {
                val failedKey = eventTime.feedMediaId() ?: player.currentMediaItem?.mediaId
                    ?.takeIf { player.playerError === error }
                if (watchGate.failed(failedKey)) errorId = prepared?.itemId
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    resumed = false
                    restorePlay = player.playWhenReady
                    hold(false)
                    player.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    resumed = true
                    if (restorePlay && player.currentMediaItem != null) player.play()
                }
                else -> Unit
            }
        }
        player.addListener(listener)
        player.addAnalyticsListener(frames)
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.removeAnalyticsListener(frames)
            player.release()
        }
    }
    DisposableEffect(host, settings.keepScreenOn, playing) {
        val previous = host.keepScreenOn
        host.keepScreenOn = settings.keepScreenOn && playing
        onDispose { host.keepScreenOn = previous }
    }
    LaunchedEffect(settings.defaultSpeed, holding) {
        player.setPlaybackSpeed(if (holding) HOLD_SPEED else settings.defaultSpeed)
    }
    LaunchedEffect(settings.loopOne, settings.autoScroll) {
        player.repeatMode = if (settings.loopOne && !settings.autoScroll) Player.REPEAT_MODE_ONE
        else Player.REPEAT_MODE_OFF
    }
    LaunchedEffect(active?.id, retryNonce) {
        hold(false)
        watchGate.select(active?.id)
        prepared = null
        player.stop()
        player.clearMediaItems()
        renderedId = null
        endedId = null
        errorId = null
        val item = active ?: return@LaunchedEffect
        onSettled(item.id, pager.settledPage)
        if (item.isVideo) {
            try {
                val request = withContext(Dispatchers.IO) { model.library.playback(item) }
                val load = watchGate.begin(item.id)
                prepared = load
                player.setMediaItem(
                    MediaItem.Builder().setUri(request.uri).setMediaId(load.mediaId).build(),
                )
                player.prepare()
                player.playWhenReady = resumed
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errorId = item.id
            }
        }
    }
    val pagerMoving = pager.isScrollInProgress
    LaunchedEffect(prepared, renderedId, errorId, playing, resumed, pagerMoving, active?.id) {
        val visible = active?.id.takeUnless { pagerMoving || errorId == active?.id }
        val watched = watchGate.record(player.currentMediaItem?.mediaId, visible,
            player.isPlaying, resumed)
        if (watched != null) model.update { model.library.markWatched(watched) }
    }

    suspend fun nextPage() {
        val next = pager.currentPage + 1
        if (next < pager.pageCount) {
            pager.animateScrollToPage(next, animationSpec = NgMotion.gentle())
        }
    }
    LaunchedEffect(endedId, active?.id, resumed, touching, holding, sheet) {
        if (endedId != null && endedId == active?.id && resumed && !touching && !holding &&
            sheet == null
        ) {
            endedId = null
            nextPage()
        }
    }
    LaunchedEffect(active?.id, settings, resumed, touching, sheet) {
        if (active?.isVideo != false || !settings.autoScroll || !resumed || touching ||
            sheet != null
        ) return@LaunchedEffect
        delay(settings.autoScrollPhotoSeconds * 1000L)
        nextPage()
    }

    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        navReserve
    Box(Modifier.fillMaxSize()) {
        VerticalPager(
            state = pager,
            key = { items[it].id },
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val item = items[page]
            FeedPage(
                model,
                item,
                isCurrent = pager.settledPage == page,
                videoReady = renderedId == item.id,
                playbackError = errorId == item.id,
                player = player,
                bottomReserve = bottom + NgSpace.xxl,
                onSheet = { sheet = it },
                onHold = ::hold,
                onTouch = { touching = it },
                onRetry = { if (item.id == active?.id && errorId == item.id) retryNonce++ },
            )
        }
        if (holding) Text(
            stringResource(R.string.feed_speed, speedLabel(HOLD_SPEED)),
            Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = NgSpace.xxl * (if (savedFolders) 4 else 3))
                .chromeGlass(NgRadius.Pill)
                .padding(horizontal = NgSpace.m, vertical = NgSpace.s),
        )
        if (active?.isVideo == true && errorId != active.id) SeekBar(
            player,
            active.id,
            prepared?.mediaId,
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = bottom, start = NgSpace.l, end = NgSpace.l),
        )
    }
    sheet?.let { selection ->
        byId[selection.id]?.let { item ->
            when (selection) {
                is FeedSheet.Playlists -> PlaylistSheet(model, item) { sheet = null }
                is FeedSheet.Notes -> NotesSheet(model, item) { sheet = null }
                is FeedSheet.Info -> InfoSheet(model, item) { sheet = null }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun SeekBar(player: Player, id: Long, mediaId: String?, modifier: Modifier = Modifier) {
    var progress by remember(id, mediaId) { mutableFloatStateOf(0f) }
    var dragging by remember(id, mediaId) { mutableStateOf<Float?>(null) }
    var ready by remember(id, mediaId) { mutableStateOf(false) }
    LaunchedEffect(player, id, mediaId) {
        while (true) {
            val duration = player.duration
            ready = mediaId != null && duration > 0 && player.currentMediaItem?.mediaId == mediaId
            if (ready) progress = (player.currentPosition.toFloat() / duration).coerceIn(0f, 1f)
            delay(200)
        }
    }
    Slider(
        value = dragging ?: progress,
        enabled = ready,
        onValueChange = { dragging = it },
        onValueChangeFinished = {
            dragging?.let { player.seekTo((player.duration * it).toLong().coerceAtLeast(0L)) }
            dragging = null
        },
        modifier = modifier.fillMaxWidth(),
    )
}
