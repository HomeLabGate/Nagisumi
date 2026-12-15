// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewerPageKeyTest {
    @Test fun removedImageDoesNotFallBackToFirstRemainingImage() {
        assertNull(viewerPageIndex(listOf("12", "34"), "22"))
        assertNull(viewerPageIndex(emptyList(), "22"))
        assertNull(viewerPageIndex(listOf("12"), null))
    }

    @Test fun savedMediaKeyKeepsTheSameImageWhenItsPositionChanges() {
        assertEquals(0, viewerPageIndex(listOf("12", "22", "34"), "12"))
        assertEquals(2, viewerPageIndex(listOf("34", "22", "12"), "12"))
    }

    @Test fun aRemovedCurrentPageCannotFallBackToTheOriginallyRequestedImage() {
        assertNull(viewerPageIndex(listOf("12", "34"), "22"))
        assertEquals(0, viewerPageIndex(listOf("12", "34"), "12"))
    }
}
