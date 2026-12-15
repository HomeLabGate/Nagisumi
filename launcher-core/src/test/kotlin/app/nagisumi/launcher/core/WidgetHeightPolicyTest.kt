// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetHeightPolicyTest {
    @Test
    fun onlyVerticallyResizableProvidersHaveOptions() {
        assertNull(widgetHeightBounds(false, 300, 150, 550, 2.5f))
        assertNull(widgetHeightBounds(true, 300, 150, 135, 2.5f))
        val bounds = requireNotNull(widgetHeightBounds(true, 300, 152, 552, 2.5f))
        assertEquals(120, bounds.clamp(null))
        assertEquals(61, bounds.clamp(40))
        assertEquals(220, bounds.clamp(999))
    }

    @Test
    fun widgetHeightStaysLocalAndRemovingTheWidgetDropsItsSize() {
        val settings = LauncherSettings(widgets = listOf(17)).withWidgetHeight(17, 144)
        assertEquals(settings, LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(settings)))
        assertEquals(emptyMap<Int, Int>(), settings.withWidgetRemoved(17).widgetHeights)
        assertEquals(settings, settings.withWidgetHeight(99, 190))
        val payload = SettingsBackup.export(settings)
        assertFalse(payload.contains("\"17\""))
        val decoded = SettingsBackup.import(payload) as Outcome.Success
        assertEquals(emptyMap<Int, Int>(), decoded.value.widgetHeights)
    }
}
