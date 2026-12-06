// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import android.graphics.Rect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgMotion
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.common.AppIcon
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import kotlinx.coroutines.launch

enum class DrawerValue { Closed, Open }

/** Drag state shared by the home page (swipe up) and the sheet itself. */
@OptIn(ExperimentalFoundationApi::class)
class DrawerState(initial: DrawerValue) {
    internal val draggable = AnchoredDraggableState(initialValue = initial)

    val isOpen: Boolean get() = draggable.settledValue == DrawerValue.Open
    val isClosed: Boolean get() = draggable.settledValue == DrawerValue.Closed
    suspend fun open() = draggable.animateTo(DrawerValue.Open, NgMotion.spring())
    suspend fun close() = draggable.animateTo(DrawerValue.Closed, NgMotion.spring())
}

@Composable
fun rememberDrawerState(initiallyOpen: Boolean): DrawerState =
    remember { DrawerState(if (initiallyOpen) DrawerValue.Open else DrawerValue.Closed) }

/**
 * Drives the sheet from vertical drags anywhere inside [content]'s box, and keeps list scrolling
 * from fighting the sheet: dragging down at the top of the grid pulls the sheet closed.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.drawerDraggable(state: DrawerState): Modifier {
    val connection = remember(state) { DrawerNestedScroll(state) }
    return this
        .anchoredDraggable(state.draggable, Orientation.Vertical)
        .nestedScroll(connection)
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
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerSheet(
    state: DrawerState,
    apps: List<AppEntry>,
    columns: Int,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    LaunchedEffect(state.draggable.settledValue) {
        if (state.isOpen) haptics.tick() else gridState.scrollToItem(0)
    }

    Column(
        modifier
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
            .offset {
                val y = state.draggable.offset
                // Anchors arrive after first measure; park the sheet off-screen until then.
                IntOffset(0, if (y.isNaN()) Int.MAX_VALUE / 2 else y.toInt())
            }
            .background(NgColors.Surface.copy(alpha = 0.96f), NgRadius.Sheet)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        AppGrid(
            apps = apps,
            columns = columns,
            iconLoader = iconLoader,
            gridState = gridState,
            onLaunch = { key, bounds ->
                if (onLaunch(key, bounds)) scope.launch { state.close() }
            },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

@Composable
private fun AppGrid(
    apps: List<AppEntry>,
    columns: Int,
    iconLoader: IconLoader,
    gridState: LazyGridState,
    onLaunch: (AppKey, Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = modifier.padding(horizontal = NgSpace.m),
        verticalArrangement = Arrangement.spacedBy(NgSpace.l),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = NgSpace.xl),
    ) {
        items(apps, key = { it.key.serialize() }) { app ->
            AppCell(app, iconLoader, onLaunch)
        }
    }
}

@Composable
private fun AppCell(app: AppEntry, iconLoader: IconLoader, onLaunch: (AppKey, Rect?) -> Unit) {
    var bounds by remember { mutableStateOf<Rect?>(null) }
    Column(
        modifier = Modifier
            .onGloballyPositioned { coords ->
                val r = coords.boundsInWindow()
                bounds = Rect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
            }
            .clickable { onLaunch(app.key, bounds) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
    ) {
        AppIcon(app.key, iconLoader)
        BasicText(
            text = app.label,
            style = NgType.label.copy(color = NgColors.TextPrimary, textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}
