// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.icons

import java.text.Normalizer
import java.util.Locale

private fun searchableName(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFKC).lowercase(Locale.ROOT).trim()

internal fun matchesBundledIcon(label: String, query: String): Boolean {
    val name = searchableName(label)
    return searchableName(query).split(Regex("\\s+")).filter(String::isNotEmpty)
        .all { it in name }
}

/** Drop the dark tile surface while preserving alpha and the brighter brush strokes. */
internal fun inkPreviewPixel(pixel: Int): Int {
    val originalAlpha = (pixel ushr 24) and 255
    val r = (pixel ushr 16) and 255
    val g = (pixel ushr 8) and 255
    val b = pixel and 255
    val luma = (54 * r + 183 * g + 19 * b) / 256
    val ink = ((luma - 28) * 255 / 227).coerceIn(0, 255)
    val alpha = originalAlpha * ink / 255
    return (alpha shl 24) or 0x00EDE6D7
}
