// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import kotlin.math.floor
import kotlin.math.roundToInt

/** Evenly samples section indices, retaining both ends whenever two labels fit. */
internal fun railAnchors(sectionCount: Int, slots: Int): List<Int> {
    val count = slots.coerceAtLeast(0).coerceAtMost(sectionCount)
    return when (count) {
        0 -> emptyList()
        1 -> listOf(sectionCount - 1)
        else -> List(count) { (it * (sectionCount - 1f) / (count - 1)).roundToInt() }
    }
}

/** The same equal-height slots place the labels and hit-test taps. */
internal fun railTap(anchors: List<Int>, fraction: Float): Int? {
    if (anchors.isEmpty()) return null
    return anchors[(fraction.coerceIn(0f, 1f) * anchors.size)
        .toInt().coerceAtMost(anchors.lastIndex)]
}

/** Dragging can reach every section; visible glyph centers always land on their own letter. */
internal fun railDrag(anchors: List<Int>, sectionCount: Int, fraction: Float): Int? {
    if (anchors.isEmpty()) return null
    val position = fraction.coerceIn(0f, 1f) * anchors.size - 0.5f
    val from = floor(position).toInt()
    val start = anchors.getOrNull(from) ?: if (from < 0) 0 else sectionCount - 1
    val end = anchors.getOrNull(from + 1) ?: (sectionCount - 1)
    val ratio = when {
        from < 0 -> (position + 0.5f) * 2f
        from >= anchors.lastIndex -> (position - from) * 2f
        else -> position - from
    }
    return (start + (end - start) * ratio).roundToInt().coerceIn(0, sectionCount - 1)
}
