// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetHeightTest {
    @Test
    fun fixedHeightProviderIgnoresStoredResize() {
        val bounds = widgetHeight(110, 60, 240, false)
        assertFalse(bounds.canResize)
        assertEquals(110, bounds.resolve(180))
    }

    @Test
    fun dimensionsRespectProviderLimitsAndRetainTheDefault() {
        val bounds = widgetHeight(128, 72, 220, true)
        assertTrue(bounds.canResize)
        assertEquals(128, bounds.resolve(null))
        assertEquals(160, bounds.resolve(160))
        assertEquals(72, bounds.resolve(48))
        assertEquals(220, bounds.resolve(250))
    }

    @Test
    fun hostCapsOversizedOptionsWithoutShrinkingDefaultSize() {
        val regular = widgetHeight(200, null, 2000, true)
        assertEquals(480, regular.maximum)
        val tall = widgetHeight(520, 200, null, true)
        assertEquals(520, tall.resolve(null))
        assertEquals(520, tall.maximum)
    }

    @Test
    fun roundedProviderMaximumStillFitsAWidgetSmallerThanLauncherMinimum() {
        val bounds = widgetHeight(32, 16, 31, true)
        assertEquals(31, bounds.resolve(null))
        assertFalse(bounds.canResize)
    }
}
