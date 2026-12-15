// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.launcher.core.SimplePageLayout
import kotlinx.coroutines.delay

/** One page per deliberate edge hold; leaving the edge arms the next one. */
@Composable
internal fun Modifier.simpleReorderGesture(
    editor: SimpleOrderEditor,
    pager: PagerState,
    layout: SimplePageLayout,
    columns: Int,
    rowHeight: Dp,
): Modifier {
    val metrics by rememberUpdatedState(layout)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val rowPx = with(density) { rowHeight.toPx() }
    val top = with(density) { NgSpace.m.toPx() }
    val edgeWidth = with(density) { NgSpace.xl.toPx() }
    var direction by remember { mutableIntStateOf(0) }
    var position by remember { mutableStateOf(Offset.Zero) }
    var width by remember { mutableIntStateOf(1) }

    fun tile(point: Offset, page: Int): Int {
        val rows = metrics.capacity / columns
        val x = if (rtl) width - point.x else point.x
        val col = (x * columns / width).toInt().coerceIn(0, columns - 1)
        val row = ((point.y - top) / rowPx).toInt().coerceIn(0, rows - 1)
        return page * metrics.capacity + row * columns + col
    }

    LaunchedEffect(editor.dragged, direction) {
        if (editor.dragged == null || direction == 0) return@LaunchedEffect
        delay(570)
        val target = pager.settledPage + direction
        if (target in 0 until metrics.pageCount && editor.dragged != null) {
            pager.scrollToPage(target)
            editor.dragTo(tile(position, target))
        }
    }
    return pointerInput(editor, rtl, rowPx, columns) {
        detectDragGesturesAfterLongPress(
            onDragStart = { point ->
                width = size.width.coerceAtLeast(1)
                position = point
                val page = pager.settledPage
                val index = tile(point, page) - page * metrics.capacity
                metrics.keysOn(page).getOrNull(index)?.let(editor::startDrag)
            },
            onDragEnd = {
                direction = 0
                editor.endDrag(commit = true)
            },
            onDragCancel = {
                direction = 0
                editor.endDrag(commit = false)
            },
        ) { change, _ ->
            if (editor.dragged != null) {
                position = change.position
                val logicalX = if (rtl) width - position.x else position.x
                direction = when {
                    logicalX < edgeWidth -> -1
                    logicalX > width - edgeWidth -> 1
                    else -> 0
                }
                if (direction == 0) editor.dragTo(tile(position, pager.settledPage))
            }
        }
    }
}
