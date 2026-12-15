// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import kotlin.math.min

internal data class ViewerBounds(val width: Float, val height: Float, val fittedWidth: Float, val fittedHeight: Float)

internal fun fitViewerBounds(width: Float, height: Float, imageWidth: Float, imageHeight: Float): ViewerBounds {
    val fit = if (imageWidth > 0 && imageWidth.isFinite() && imageHeight > 0 && imageHeight.isFinite()) {
        min(width / imageWidth, height / imageHeight)
    } else {
        0f
    }
    return ViewerBounds(width, height, if (fit > 0f) imageWidth * fit else width,
        if (fit > 0f) imageHeight * fit else height)
}

internal data class ViewerTransform(val scale: Float = 1f, val x: Float = 0f, val y: Float = 0f) {
    fun apply(
        bounds: ViewerBounds,
        zoom: Float = 1f,
        dx: Float = 0f,
        dy: Float = 0f,
        focusX: Float = 0f,
        focusY: Float = 0f,
    ): ViewerMotion {
        if (bounds.width <= 0f || bounds.height <= 0f) return ViewerMotion(this, 0f)
        val nextScale = (scale * (zoom.takeIf { it.isFinite() } ?: 1f)).coerceIn(1f, 4f)
        val factor = nextScale / scale
        val limitX = ((bounds.fittedWidth * nextScale - bounds.width) / 2f).coerceAtLeast(0f)
        val limitY = ((bounds.fittedHeight * nextScale - bounds.height) / 2f).coerceAtLeast(0f)
        val proposedX = (x - focusX) * factor + focusX + dx
        val nextX = proposedX.coerceIn(-limitX, limitX)
        val nextY = ((y - focusY) * factor + focusY + dy).coerceIn(-limitY, limitY)
        return ViewerMotion(ViewerTransform(nextScale, nextX, nextY), proposedX - nextX)
    }
}

internal data class ViewerMotion(val value: ViewerTransform, val leftoverX: Float)

internal fun extendViewerEdgeTravel(previous: Float, remainder: Float): Float =
    if ((previous < 0f && remainder < 0f) || (previous > 0f && remainder > 0f)) previous + remainder
    else remainder
