// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

internal data class SheetColumnWindow(val first: Int, val endExclusive: Int)

/** The viewport excludes the frozen row-number gutter. At most two extra cells per edge. */
internal fun sheetColumnWindow(
    columns: Int,
    scrollPx: Int,
    viewportWidthPx: Int,
    columnWidthPx: Int,
): SheetColumnWindow {
    if (columns <= 0 || viewportWidthPx <= 0 || columnWidthPx <= 0) return SheetColumnWindow(0, 0)
    val maxOffset = (columns.toLong() * columnWidthPx - viewportWidthPx).coerceAtLeast(0)
    val offset = scrollPx.toLong().coerceIn(0, maxOffset)
    val firstVisible = (offset / columnWidthPx).toInt().coerceIn(0, columns - 1)
    val endVisible = ((offset + viewportWidthPx + columnWidthPx - 1L) / columnWidthPx)
        .toInt().coerceIn(firstVisible + 1, columns)
    return SheetColumnWindow((firstVisible - 2).coerceAtLeast(0), (endVisible + 2).coerceAtMost(columns))
}
