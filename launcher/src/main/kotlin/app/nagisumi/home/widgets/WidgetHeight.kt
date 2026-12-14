// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.widgets

/** Full host-view bounds in whole dp, before Android deducts widget padding. */
internal data class WidgetHeight(val minimum: Int, val original: Int, val maximum: Int) {
    val canResize: Boolean get() = maximum > minimum

    fun resolve(saved: Int?): Int = (saved ?: original).coerceIn(minimum, maximum)
}

// Launcher policy for a full-width, vertically scrollable widget column.
private const val COMFORTABLE_MIN_DP = 48
private const val FALLBACK_MAX_DP = 480

/** The caller filters invalid provider bounds before rounding pixels to dp. */
internal fun widgetHeight(
    defaultDp: Int,
    minResizeDp: Int?,
    maxResizeDp: Int?,
    verticalResize: Boolean,
): WidgetHeight {
    val providerMax = maxResizeDp?.takeIf { it > 0 }
    val original = defaultDp.coerceAtLeast(COMFORTABLE_MIN_DP)
    if (!verticalResize) return WidgetHeight(original, original, original)
    val hostMax = maxOf(original, FALLBACK_MAX_DP)
    val maximum = providerMax?.coerceAtMost(hostMax) ?: hostMax
    val minimum = (minResizeDp?.takeIf { it in 1..defaultDp } ?: defaultDp)
        .coerceIn(COMFORTABLE_MIN_DP.coerceAtMost(maximum), maximum)
    return WidgetHeight(minimum, original.coerceIn(minimum, maximum), maximum)
}
