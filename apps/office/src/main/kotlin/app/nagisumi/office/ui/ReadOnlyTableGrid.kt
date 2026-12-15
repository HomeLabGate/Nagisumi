// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgGlass
import app.nagisumi.core.design.theme.NgSpace

/** Viewer only. Editing remains on TableGrid and never shares this viewport's callbacks. */
@Composable
internal fun ReadOnlyTableGrid(
    rows: List<List<String>>,
    columns: Int,
    horizontal: ScrollState = rememberScrollState(),
    vertical: LazyListState = rememberLazyListState(),
) {
    val density = LocalDensity.current
    val availableColumns = columns.coerceAtLeast(0)
    // Spreadsheet letter order starts at the left; cell text itself retains native bidi.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportPx = constraints.maxWidth
            val cellPx = with(density) { (NgSpace.screenH * 6).roundToPx() }.coerceAtLeast(1)
            val gutterPx = with(density) { (NgSpace.xxl + NgSpace.m).roundToPx() }
                .coerceIn(0, (viewportPx - 1).coerceAtLeast(0))
            val cellWidth = with(density) { cellPx.toDp() }
            val gutter = with(density) { gutterPx.toDp() }
            val window by remember(horizontal, viewportPx, gutterPx, cellPx, availableColumns) {
                derivedStateOf {
                    sheetColumnWindow(availableColumns, horizontal.value, viewportPx - gutterPx, cellPx)
                }
            }
            Column(
                Modifier.fillMaxSize().horizontalScroll(horizontal)
                    .width(gutter + cellWidth * availableColumns.coerceAtLeast(1)),
            ) {
                ReadOnlyGridRow(
                    gutterLabel = "#", gutter = gutter, width = cellWidth,
                    rowHeight = 44.dp, horizontal = horizontal, columns = availableColumns,
                    window = window, header = true, text = ::columnName,
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    state = vertical,
                    contentPadding = PaddingValues(bottom = NgSpace.xxl),
                ) {
                    itemsIndexed(rows, key = { index, _ -> index }) { rowIndex, row ->
                        ReadOnlyGridRow(
                            gutterLabel = (rowIndex + 1).toString(), gutter = gutter, width = cellWidth,
                            rowHeight = 64.dp, horizontal = horizontal, columns = availableColumns,
                            window = window, header = false, text = { index -> row.getOrNull(index).orEmpty() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyGridRow(
    gutterLabel: String,
    gutter: Dp,
    width: Dp,
    rowHeight: Dp,
    horizontal: ScrollState,
    columns: Int,
    window: SheetColumnWindow,
    header: Boolean,
    text: (Int) -> String,
) {
    Row(Modifier.height(rowHeight).then(if (header) Modifier.background(NgColors.SurfaceHigh) else Modifier)) {
        // Offset only in layout, keeping the opaque gutter frozen without recomposing per pixel.
        Row(
            Modifier.zIndex(1f).offset { IntOffset(horizontal.value, 0) }
                .width(gutter).fillMaxHeight().background(NgColors.SurfaceHigh),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(gutterLabel, Modifier.weight(1f), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium, color = NgColors.TextSecondary)
        }
        Spacer(Modifier.width(width * window.first))
        for (column in window.first until window.endExclusive) {
            val value = text(column)
            Row(
                Modifier.width(width).fillMaxHeight().border(NgGlass.border, NgColors.Divider)
                    .padding(NgSpace.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    value,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = when {
                        header -> TextAlign.Center
                        value.toDoubleOrNull() != null -> TextAlign.End
                        else -> TextAlign.Start
                    },
                    style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.width(width * (columns - window.endExclusive)))
    }
}
