// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ViewerTransformTest {
    private val square = fitViewerBounds(100f, 100f, 100f, 100f)

    @Test fun panIsConsumedUntilTheImageReachesItsRealEdge() {
        val zoom = ViewerTransform().apply(square, zoom = 2f).value
        val pan = zoom.apply(square, dx = -30f)
        assertEquals(-30f, pan.value.x, 0f)
        assertEquals(0f, pan.leftoverX, 0f)
        val edge = pan.value.apply(square, dx = -35f)
        assertEquals(-50f, edge.value.x, 0f)
        assertEquals(-15f, edge.leftoverX, 0f)
    }

    @Test fun narrowImageDoesNotPanThroughLetterboxing() {
        val portrait = fitViewerBounds(100f, 100f, 50f, 100f)
        val pan = ViewerTransform(2f).apply(portrait, dx = 40f, dy = -80f)
        assertEquals(0f, pan.value.x, 0f)
        assertEquals(-50f, pan.value.y, 0f)
        assertEquals(40f, pan.leftoverX, 0f)
    }

    @Test fun scalingKeepsPinchFocusAndFitsAfterRotation() {
        val zoom = ViewerTransform().apply(square, zoom = 2f, focusX = 12f).value
        assertEquals(-12f, zoom.x, 0f)
        val landscape = fitViewerBounds(300f, 100f, 100f, 100f)
        assertEquals(0f, zoom.apply(landscape).value.x, 0f)
        assertEquals(1f, zoom.apply(square, zoom = .1f).value.scale, 0f)
    }

    @Test fun reversingDirectionDoesNotCarryOldEdgeDistance() {
        assertEquals(-80f, extendViewerEdgeTravel(-45f, -35f), 0f)
        assertEquals(15f, extendViewerEdgeTravel(-80f, 15f), 0f)
    }
}
