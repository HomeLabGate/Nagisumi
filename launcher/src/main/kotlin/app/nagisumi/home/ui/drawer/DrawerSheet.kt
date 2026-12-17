// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import android.graphics.Rect
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.saveable.rememberSaveable
import app.nagisumi.home.R
import app.nagisumi.launcher.core.LetterIndex
import app.nagisumi.launcher.core.AppRole
import app.nagisumi.launcher.core.SearchRanker
import app.nagisumi.launcher.core.SuiteApps
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgGlass
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.common.AppIcon
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.NotificationBadgeMode
import kotlinx.coroutines.launch

// With real blur behind the window the sheet can be see-through; without it stay nearly opaque.
private const val SHEET_ALPHA_BLURRED = 0.6f
private const val SHEET_ALPHA_SOLID = 0.96f

// Change anchors only after half the travel or a deliberate fling, not on every small drag.
private const val DRAWER_POSITIONAL_THRESHOLD_FRACTION = 0.5f
private const val DRAWER_VELOCITY_THRESHOLD = 400f

enum class DrawerValue { Closed, Open }

/** Drag state shared by the home page (swipe up) and the sheet itself. */
@OptIn(ExperimentalFoundationApi::class)
class DrawerState(initial: DrawerValue, private val reducedMotion: Boolean = false) {
    internal val draggable = AnchoredDraggableState(
        initialValue = initial,
        positionalThreshold = { distance -> distance * DRAWER_POSITIONAL_THRESHOLD_FRACTION },
        velocityThreshold = { DRAWER_VELOCITY_THRESHOLD },
        snapAnimationSpec = NgMotion.springOrFade(reducedMotion),
        decayAnimationSpec = exponentialDecay(),
    )

    /** 0 = closed, 1 = fully open; follows the drag and the settle animation. */
    val fraction: Float
        get() {
            val offset = draggable.offset
            val closed = draggable.anchors.positionOf(DrawerValue.Closed)
            if (offset.isNaN() || closed.isNaN() || closed <= 0f) {
                return if (isOpen) 1f else 0f
            }
            return (1f - offset / closed).coerceIn(0f, 1f)
        }

    val isOpen: Boolean get() = draggable.settledValue == DrawerValue.Open
    val isClosed: Boolean get() = draggable.settledValue == DrawerValue.Closed
    val visible: Boolean get() = fraction > 0f || draggable.targetValue == DrawerValue.Open

    // A batched UP can carry the last part of a swipe after the last drag delta.
    internal fun finishOpeningDrag(travel: Float, lastDelta: Float) {
        val height = draggable.anchors.positionOf(DrawerValue.Closed)
        val halfway = height * DRAWER_POSITIONAL_THRESHOLD_FRACTION
        if (isClosed && travel >= halfway && lastDelta < 0f &&
            draggable.offset > halfway && draggable.offset < height
        ) {
            draggable.dispatchRawDelta(lastDelta)
        }
    }

    suspend fun open() =
        draggable.animateTo(DrawerValue.Open, NgMotion.springOrFade(reducedMotion))

    suspend fun close() =
        draggable.animateTo(DrawerValue.Closed, NgMotion.springOrFade(reducedMotion))

    suspend fun snapClosed() = draggable.snapTo(DrawerValue.Closed)
}

@Composable
fun rememberDrawerState(initiallyOpen: Boolean): DrawerState {
    val reduced = NgMotion.rememberReduced()
    return remember(reduced) {
        DrawerState(
            if (initiallyOpen) DrawerValue.Open else DrawerValue.Closed,
            reducedMotion = reduced,
        )
    }
}

/**
 * Handles the direct drawer drag. Widgets can opt out without changing the drawer's anchors.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.drawerDraggable(state: DrawerState, enabled: Boolean): Modifier {
    return this
        .pointerInput(state, enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false, pass = PointerEventPass.Initial,
                )
                if (!state.isClosed || state.visible) return@awaitEachGesture
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.singleOrNull() ?: break
                    if (change.id != down.id) break
                    if (change.changedToUpIgnoreConsumed()) {
                        state.finishOpeningDrag(
                            down.position.y - change.position.y,
                            change.position.y - change.previousPosition.y,
                        )
                        break
                    }
                }
            }
        }
        .anchoredDraggable(state.draggable, Orientation.Vertical, enabled = enabled)
}

@OptIn(ExperimentalFoundationApi::class)
private class DrawerNestedScroll(private val state: DrawerState) : NestedScrollConnection {
    private val draggable get() = state.draggable

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val delta = available.y
        val offset = draggable.offset
        // Moving up while the sheet is not fully open: move the sheet before the list.
        return if (source == NestedScrollSource.UserInput && delta < 0 && !offset.isNaN() &&
            offset > draggable.anchors.minPosition()
        ) {
            Offset(0f, draggable.dispatchRawDelta(delta))
        } else {
            Offset.Zero
        }
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (source == NestedScrollSource.UserInput && available.y > 0) {
        Offset(0f, draggable.dispatchRawDelta(available.y))
    } else {
        Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val offset = draggable.offset
        return if (available.y < 0 && !offset.isNaN() &&
            offset > draggable.anchors.minPosition()
        ) {
            draggable.settle(available.y)
            available
        } else {
            Velocity.Zero
        }
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        draggable.settle(available.y)
        return available
    }
}

/** Full-height glass drawer with the app grid. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DrawerSheet(
    state: DrawerState,
    desktopRequest: Long,
    apps: List<AppEntry>,
    columns: Int,
    iconLoader: IconLoader,
    openKeyboardOnDrawer: Boolean,
    showSuiteApps: Boolean,
    pickSlot: Int?,
    dock: List<AppKey?> = emptyList(),
    roleDefaults: Map<AppRole, String>,
    onLaunch: (AppKey, Rect?) -> Boolean,
    onLongPress: (AppEntry, Rect) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onWebSearch: (String) -> Unit,
    translucent: Boolean,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable(desktopRequest) { mutableStateOf("") }
    val results = remember(query, apps, roleDefaults) {
        SearchRanker.rank(query, apps, roleDefaults)
    }
    val suiteApps = remember(apps) { SuiteApps.installedForDrawer(apps) }
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val drawerVisible by remember(state) { derivedStateOf { state.visible } }
    val picking = pickSlot != null
    val dockSlots = remember(dock) {
        dock.mapIndexedNotNull { index, key -> key?.let { it to index } }.toMap()
    }
    // Don't open an app menu that can edit pins while a dock pick is in progress.
    val longPress = onLongPress.takeUnless { picking }

    val focusManager = LocalFocusManager.current
    LaunchedEffect(state.draggable.settledValue) {
        if (state.isOpen) {
            haptics.tick()
        } else {
            // Clear the query first: while a query is shown the grid is not
            // laid out, and scrollToItem then suspends, so the old text used
            // to survive closing the drawer (and showed up in the dock picker).
            focusManager.clearFocus()
            query = ""
            gridState.scrollToItem(0)
        }
    }
    val launch: (AppKey, Rect?) -> Unit = { key, bounds ->
        if (onLaunch(key, bounds)) scope.launch { state.close() }
    }

    val chrome = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val drawerScrollConnection = remember(state) { DrawerNestedScroll(state) }
    Column(
        // Only drawer descendants hand their vertical scroll to the sheet, never Home widgets.
        modifier
            .nestedScroll(drawerScrollConnection)
            .fillMaxSize()
            .onSizeChanged { size ->
                val closed = size.height.toFloat()
                state.draggable.updateAnchors(
                    DraggableAnchors {
                        DrawerValue.Closed at closed
                        DrawerValue.Open at 0f
                    },
                )
            }
            .graphicsLayer {
                // Move the existing layer rather than laying out the grid during a swipe.
                val y = state.draggable.offset
                translationY = if (y.isNaN()) size.height else y.coerceIn(0f, size.height)
            }
            .semantics { if (!drawerVisible) hideFromAccessibility() }
            .background(
                NgColors.Surface.copy(
                    alpha = if (translucent) SHEET_ALPHA_BLURRED else SHEET_ALPHA_SOLID,
                ),
                NgRadius.Sheet,
            )
            .windowInsetsPadding(chrome)
            // Reserve the settled IME viewport once for both the grid and search results.
            // The outer onSizeChanged still measures the full sheet for its drag anchors.
            .windowInsetsPadding(WindowInsets.imeAnimationTarget),
    ) {
        Row(
            Modifier.padding(horizontal = NgSpace.m, vertical = NgSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
        ) {
            SearchPill(
                query = query,
                onQueryChange = { query = it },
                onGo = {
                    val top = results.firstOrNull()
                    if (top != null) {
                        launch(top.key, null)
                    } else if (!picking && query.isNotBlank()) {
                        onWebSearch(query.trim())
                    }
                },
                enabled = state.isOpen,
                focusOnOpen = openKeyboardOnDrawer && state.isOpen,
                modifier = Modifier.weight(1f),
                mic = {
                    VoiceSearchMic(
                        active = state.isOpen,
                        query = query,
                        onQueryChange = { if (state.isOpen) query = it },
                        onOpenVoiceSettings = onOpenVoiceSettings,
                    )
                },
            )
            IconButton(onClick = {
                if (picking) scope.launch { state.close() } else onOpenSettings()
            }) {
                Icon(
                    imageVector = if (picking) Icons.Outlined.Close else Icons.Outlined.Settings,
                    contentDescription = stringResource(
                        if (picking) android.R.string.cancel else R.string.settings_open,
                    ),
                    tint = NgColors.TextSecondary,
                )
            }
        }
        if (pickSlot != null) {
            BasicText(
                text = stringResource(R.string.dock_choose_slot, pickSlot + 1),
                style = NgType.body.copy(color = NgColors.TextPrimary),
                modifier = Modifier.padding(start = NgSpace.screenH, bottom = NgSpace.m),
            )
        }
        val showGrid = query.isBlank()
        // Keep the cells composed but unplaced and untouchable beneath search results.
        val gridModifier = if (showGrid) Modifier.weight(1f) else Modifier.layout { _, _ ->
            layout(0, 0) {}
        }
        BoxWithConstraints(gridModifier.fillMaxWidth()) {
            val letters = remember(apps) { LetterIndex.build(apps) }
            val fontExtra = with(LocalDensity.current) {
                (NgType.label.lineHeight.toDp() - 16.dp).coerceAtLeast(0.dp)
            }
            val compactRows = picking || maxHeight < 144.dp + fontExtra
            val railWidth = if (letters.isNotEmpty()) DrawerRailWidth else 0.dp
            val gridWidth = maxWidth - railWidth - NgSpace.m * 2
            val fitColumns = (gridWidth / 60.dp).toInt().coerceAtLeast(1)
            val showSuite = !picking && showSuiteApps && suiteApps.isNotEmpty() &&
                maxHeight >= 340.dp + fontExtra * 3
            Column {
                // Keep two usable rows before spending height on duplicate suite shortcuts.
                if (showSuite) {
                    SuiteRow(
                        apps = suiteApps,
                        iconLoader = iconLoader,
                        onLaunch = launch,
                        onLongPress = onLongPress,
                    )
                }
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    AppGrid(
                        apps = apps,
                        columns = if (compactRows) 1 else columns.coerceAtMost(fitColumns),
                        compactRows = compactRows,
                        iconLoader = iconLoader,
                        gridState = gridState,
                        onLaunch = launch,
                        onLongPress = longPress,
                        dockSlots = dockSlots,
                        pickingSlot = pickSlot,
                        modifier = Modifier.weight(1f),
                    )
                    LetterScrubber(
                        letters = letters,
                        onJump = { index -> scope.launch { gridState.scrollToItem(index) } },
                    )
                }
            }
        }
        if (!showGrid) {
            SearchResults(
                query = query,
                results = results,
                iconLoader = iconLoader,
                onLaunch = launch,
                onLongPress = longPress,
                dockSlots = dockSlots,
                pickingSlot = pickSlot,
                onWebSearch = if (picking) null else ({ onWebSearch(query.trim()) }),
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
    }
}

/** Installed Nagisumi suite apps, pinned above the A-Z grid. */
@Composable
private fun SuiteRow(
    apps: List<AppEntry>,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: (AppEntry, Rect) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = NgSpace.screenH)
            .clip(NgRadius.Large)
            .background(NgColors.SurfaceHigh)
            .border(NgGlass.border, NgColors.Divider, NgRadius.Large),
        verticalArrangement = Arrangement.spacedBy(NgSpace.s),
    ) {
        BasicText(
            text = stringResource(R.string.drawer_suite_apps),
            style = NgType.label.copy(color = NgColors.TextSecondary),
            modifier = Modifier.padding(start = NgSpace.l, top = NgSpace.m, end = NgSpace.l),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = NgSpace.l, end = NgSpace.l, bottom = NgSpace.m),
            horizontalArrangement = Arrangement.spacedBy(NgSpace.l),
        ) {
            apps.forEach { app ->
                AppCell(app, iconLoader, onLaunch, onLongPress)
            }
        }
    }
}

@Composable
private fun AppGrid(
    apps: List<AppEntry>,
    columns: Int,
    iconLoader: IconLoader,
    gridState: LazyGridState,
    compactRows: Boolean,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: ((AppEntry, Rect) -> Unit)?,
    dockSlots: Map<AppKey, Int>,
    pickingSlot: Int?,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = modifier.padding(horizontal = NgSpace.m),
        verticalArrangement = Arrangement.spacedBy(if (compactRows) NgSpace.xs else NgSpace.l),
        contentPadding = PaddingValues(vertical = if (compactRows) NgSpace.xs else NgSpace.m),
    ) {
        items(apps, key = { it.key.serialize() }) { app ->
            if (compactRows) {
                AppListRow(
                    app, iconLoader, onLaunch, onLongPress,
                    dockSlot = dockSlots[app.key], pickingSlot = pickingSlot,
                )
            } else if (onLongPress != null) {
                AppCell(app, iconLoader, onLaunch, onLongPress)
            }
        }
    }
}

// Mapping every icon to window pixels during a scroll is wasted work until a press.
private class AppBounds {
    var coordinates: LayoutCoordinates? = null

    fun read(): Rect {
        val bounds = coordinates?.takeIf { it.isAttached }?.boundsInWindow() ?: return Rect()
        return Rect(
            bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt(),
        )
    }
}

@Composable
internal fun AppCell(
    app: AppEntry,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: ((AppEntry, Rect) -> Unit)?,
    showLabel: Boolean = true,
    badgeCount: Int = 0,
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.OFF,
) {
    val bounds = remember { AppBounds() }
    Column(
        modifier = Modifier
            .onPlaced { bounds.coordinates = it }
            .semantics(mergeDescendants = true) {
                contentDescription = app.label
                role = Role.Button
            }
            .combinedClickable(
                onLongClick = onLongPress?.let { action -> { action(app, bounds.read()) } },
                onClick = { onLaunch(app.key, bounds.read()) },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
    ) {
        AppIcon(app.key, iconLoader, badgeCount = badgeCount, badgeMode = badgeMode)
        if (showLabel) {
            BasicText(
                text = app.label,
                style = NgType.label.copy(color = NgColors.TextPrimary, textAlign = TextAlign.Center),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchResults(
    query: String,
    results: List<AppEntry>,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: ((AppEntry, Rect) -> Unit)?,
    dockSlots: Map<AppKey, Int>,
    pickingSlot: Int?,
    onWebSearch: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.padding(horizontal = NgSpace.m)) {
        if (results.isEmpty()) {
            item {
                BasicText(
                    text = if (onWebSearch == null) {
                        stringResource(R.string.dock_no_matches)
                    } else {
                        stringResource(R.string.search_web, query.trim())
                    },
                    style = NgType.body.copy(color = NgColors.TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (onWebSearch == null) Modifier
                            else Modifier.clickable(onClick = onWebSearch),
                        )
                        .padding(NgSpace.l),
                )
            }
        }
        itemsIndexed(results, key = { _, app -> app.key.serialize() }) { index, app ->
            AppListRow(
                app, iconLoader, onLaunch, onLongPress, highlight = index == 0,
                dockSlot = dockSlots[app.key], pickingSlot = pickingSlot,
            )
        }
    }
}

@Composable
internal fun AppListRow(
    app: AppEntry,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: ((AppEntry, Rect) -> Unit)?,
    highlight: Boolean = false,
    dockSlot: Int? = null,
    pickingSlot: Int? = null,
    secondaryLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val bounds = remember { AppBounds() }
    val alreadyHere = dockSlot != null && dockSlot == pickingSlot
    val badge = dockSlot?.let {
        if (alreadyHere) stringResource(R.string.dock_pinned_here)
        else stringResource(R.string.dock_pinned_slot, it + 1)
    } ?: secondaryLabel
    val description = badge?.let { stringResource(R.string.dock_app_with_pin, app.label, it) }
        ?: app.label
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(NgRadius.Small)
            .background(if (highlight) NgColors.ChromeHighlight else Color.Transparent)
            .onPlaced { bounds.coordinates = it }
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            }
            .combinedClickable(
                enabled = !alreadyHere,
                onLongClick = onLongPress?.let { action -> { action(app, bounds.read()) } },
                onClick = { onLaunch(app.key, bounds.read()) },
            )
            .padding(horizontal = NgSpace.m, vertical = NgSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NgSpace.m),
    ) {
        AppIcon(app.key, iconLoader, size = 36.dp)
        Column(Modifier.weight(1f)) {
            BasicText(
                app.label,
                modifier = if (badge == null) Modifier else Modifier.semantics {
                    hideFromAccessibility()
                },
                style = NgType.body.copy(color = NgColors.TextPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge != null) {
                BasicText(
                    badge,
                    modifier = Modifier.semantics { hideFromAccessibility() },
                    style = NgType.caption.copy(color = NgColors.TextSecondary),
                )
            }
        }
    }
}
