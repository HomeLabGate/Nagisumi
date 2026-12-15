// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import kotlin.math.ceil
import kotlin.math.floor

/** Widget height options are stored in dp, without exporting device-local host IDs. */
data class WidgetHeightBounds(val minimum: Int, val maximum: Int, val preferred: Int) {
    fun clamp(height: Int?): Int = (height ?: preferred).coerceIn(minimum, maximum)
}

fun widgetHeightBounds(
    verticalResize: Boolean,
    defaultPx: Int,
    minimumPx: Int,
    maximumPx: Int,
    density: Float,
): WidgetHeightBounds? {
    if (!verticalResize || density <= 0f || !density.isFinite()) return null
    val preferred = ceil(defaultPx / density).toInt().coerceAtLeast(48)
    val minimum = ceil((minimumPx.takeIf { it > 0 } ?: defaultPx) / density)
        .toInt().coerceAtLeast(48)
    val maximum = if (maximumPx > 0) floor(maximumPx / density).toInt()
    else maxOf(preferred, minimum, 640)
    if (maximum <= minimum) return null
    return WidgetHeightBounds(minimum, maximum, preferred.coerceIn(minimum, maximum))
}
