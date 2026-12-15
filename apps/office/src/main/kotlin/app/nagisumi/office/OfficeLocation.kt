// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office

internal data class OfficeLocation(
    val index: Int = 0,
    val sheet: String? = null,
    val row: Int = 0,
    val xDp: Int = 0,
) {
    fun validIndex(count: Int): Int = index.coerceIn(0, (count - 1).coerceAtLeast(0))

    fun sheetIndex(names: List<String>): Int =
        sheet?.let(names::indexOf)?.takeIf { it >= 0 } ?: validIndex(names.size)

    fun rowIndex(count: Int): Int = row.coerceIn(0, (count - 1).coerceAtLeast(0))
}
