// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Assert.assertEquals

class LauncherSettingsCodecTest {
    private val a = AppKey("com.example.a", "com.example.a.Main", 0)
    private val b = AppKey("com.example.b", "com.example.b.Main", 10)

    @Test
    fun roundTripKeepsEveryField() {
        val settings = LauncherSettings(
            dock = listOf(a, null, b, null, null),
            hidden = setOf(b),
            renamed = mapOf(a to "Alpha"),
            drawerColumns = 5,
            openKeyboardOnDrawer = true,
            showSuiteAppsInDrawer = false,
            dockSize = 5,
            simpleHome = true,
            simpleHomeLabels = false,
            simpleHomeDensity = SimpleHomeDensity.COMPACT,
            dockInitialized = true,
            homePromptDismissed = true,
            onboardingDone = true,
            widgets = listOf(7, 9),
            iconStyle = IconStyle.PACK,
            iconPackPackage = "com.example.icons",
        )
        assertEquals(settings, LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(settings)))
    }

    @Test
    fun simpleHomeIsOffByDefaultAndWhenKeyMissing() {
        assertFalse(LauncherSettings().simpleHome)
        assertTrue(LauncherSettings().simpleHomeLabels)
        assertFalse(LauncherSettingsCodec.decode("""{"drawerColumns":5}""").simpleHome)
    }

    @Test
    fun invalidOrMissingSimpleHomeDensityKeepsDefaultSpacing() {
        assertEquals(
            SimpleHomeDensity.BALANCED,
            LauncherSettingsCodec.decode("""{"simpleHome":true}""").simpleHomeDensity,
        )
        assertEquals(
            SimpleHomeDensity.BALANCED,
            LauncherSettingsCodec.decode("""{"simpleHomeDensity":"BOGUS"}""").simpleHomeDensity,
        )
        assertTrue(SimpleHomeDensity.ROOMY.minCellDp > SimpleHomeDensity.BALANCED.minCellDp)
        assertTrue(SimpleHomeDensity.BALANCED.minCellDp > SimpleHomeDensity.COMPACT.minCellDp)
    }

    @Test
    fun suiteRowIsOnByDefaultAndWhenKeyMissing() {
        assertTrue(LauncherSettings().showSuiteAppsInDrawer)
        val restored = LauncherSettingsCodec.decode("{\"drawerColumns\":5}")
        assertTrue(restored.showSuiteAppsInDrawer)
    }

    @Test
    fun onboardingIsNotDoneByDefaultAndWhenKeyMissing() {
        assertFalse(LauncherSettings().onboardingDone)
        val restored = LauncherSettingsCodec.decode("{\"drawerColumns\":5}")
        assertFalse(restored.onboardingDone)
        assertTrue(LauncherSettings().withOnboardingDone().onboardingDone)
    }

    @Test
    fun drawerKeyboardIsOffByDefault() {
        assertFalse(LauncherSettings().openKeyboardOnDrawer)
    }

    @Test
    fun missingDrawerKeyboardKeyDecodesAsOff() {
        val restored = LauncherSettingsCodec.decode("""{"drawerColumns":5}""")
        assertFalse(restored.openKeyboardOnDrawer)
    }

    @Test
    fun iconStyleDefaultsToSystemAndBadValuesFallBack() {
        assertEquals(IconStyle.SYSTEM, LauncherSettings().iconStyle)
        assertEquals(
            IconStyle.SYSTEM,
            LauncherSettingsCodec.decode("{\"iconStyle\":\"SPARKLY\"}").iconStyle,
        )
        assertEquals(
            IconStyle.SYSTEM,
            LauncherSettingsCodec.decode("{\"iconStyle\":\"PACK\"}").iconStyle,
        )
        val themed = LauncherSettings().withIconStyle(IconStyle.THEMED)
        assertEquals(themed, LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(themed)))
        assertEquals(
            IconStyle.SYSTEM,
            LauncherSettings().withIconStyle(IconStyle.PACK).iconStyle,
        )
    }

    @Test
    fun unknownKeysAreIgnored() {
        val text = """{"drawerColumns":5,"future":{"x":1}}"""
        assertEquals(5, LauncherSettingsCodec.decode(text).drawerColumns)
    }

    @Test
    fun invalidInputReturnsDefaults() {
        assertEquals(LauncherSettings(), LauncherSettingsCodec.decode("not json"))
        assertEquals(LauncherSettings(), LauncherSettingsCodec.decode(null))
    }

    @Test
    fun outOfRangeValuesFallBackAndBadKeysAreDropped() {
        val text = """{"drawerColumns":9,"dockSize":2,"hidden":["bad"],"dock":["bad"]}"""
        val decoded = LauncherSettingsCodec.decode(text)
        assertEquals(4, decoded.drawerColumns)
        assertEquals(4, decoded.dockSize)
        assertEquals(emptySet<AppKey>(), decoded.hidden)
        assertEquals(List<AppKey?>(4) { null }, decoded.dock)
    }
}
