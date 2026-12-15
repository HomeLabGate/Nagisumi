// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconSearchTest {
    @Test fun searchUsesTheBundledNameAndAllNormalizedTerms() {
        assertTrue(matchesBundledIcon("Nagisumi Web", "  WEB nagi "))
        assertTrue(matchesBundledIcon("Files", ""))
        assertTrue(matchesBundledIcon("Music", "ＭＵＳＩＣ"))
        assertFalse(matchesBundledIcon("Clock", "clock com.example.app"))
    }

    @Test fun blackSurfaceAndTransparentPixelsDoNotBecomeSolidMonochrome() {
        assertEquals(0, inkPreviewPixel(0xFF000000.toInt()) ushr 24)
        assertEquals(0, inkPreviewPixel(0x00FFFFFF) ushr 24)
        assertEquals(255, inkPreviewPixel(0xFFFFFFFF.toInt()) ushr 24)
        assertEquals(128, inkPreviewPixel(0x80FFFFFF.toInt()) ushr 24)
    }
}
