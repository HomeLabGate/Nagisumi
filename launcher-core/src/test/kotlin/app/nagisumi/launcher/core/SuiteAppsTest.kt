// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuiteAppsTest {
    @Test
    fun noSuiteAppsInstalled() {
        val apps = listOf(app("Maps", "com.example.maps"))
        assertTrue(SuiteApps.installed(apps).isEmpty())
    }

    @Test
    fun suiteAppsComeBackInRoleOrder() {
        val apps = listOf(
            app("Music", "app.nagisumi.music"),
            app("Maps", "com.example.maps"),
            app("Files", "app.nagisumi.files"),
        )
        assertEquals(
            listOf("app.nagisumi.files", "app.nagisumi.music"),
            SuiteApps.installed(apps).map { it.packageName },
        )
    }

    @Test
    fun releaseBuildWinsOverDebugAndWorkProfileIsSkipped() {
        val apps = listOf(
            app("Files", "app.nagisumi.files.debug"),
            app("Files", "app.nagisumi.files"),
            app("Music", "app.nagisumi.music", userId = 10),
        )
        assertEquals(
            listOf("app.nagisumi.files"),
            SuiteApps.installed(apps).map { it.packageName },
        )
    }

    @Test
    fun debugBuildCountsWhenReleaseIsAbsent() {
        val apps = listOf(app("Nearby", "app.nagisumi.nearby.debug"))
        assertEquals(
            listOf("app.nagisumi.nearby.debug"),
            SuiteApps.installed(apps).map { it.packageName },
        )
    }

    @Test
    fun terminalJoinsDrawerUnderItsNagisumiName() {
        val files = app("Files", "app.nagisumi.files")
        val termux = app("Termux", "com.termux")
        val apps = listOf(termux, files)

        val drawer = SuiteApps.installedForDrawer(apps)
        assertEquals(listOf("Files", "Terminal"), drawer.map { it.label })
        assertEquals(
            listOf("app.nagisumi.files", "com.termux"),
            drawer.map { it.packageName },
        )
        // The terminal launches its own activity; only the label changes.
        assertEquals(termux.key, drawer[1].key)
        assertEquals(termux.activityName, drawer[1].activityName)
    }

    @Test
    fun terminalIsNotARoleApp() {
        val apps = listOf(app("Termux", "com.termux"))
        assertTrue(SuiteApps.installed(apps).isEmpty())
    }

    @Test
    fun drawerIgnoresWorkProfileTerminalAndLookalikePackages() {
        val apps = listOf(
            app("Termux (work)", "com.termux", userId = 10),
            app("Termux API", "com.termux.api"),
            app("Terminal", "com.example.terminal"),
        )
        assertTrue(SuiteApps.installedForDrawer(apps).isEmpty())
    }

    @Test
    fun drawerWithoutTerminalMatchesInstalled() {
        val apps = listOf(
            app("Music", "app.nagisumi.music"),
            app("Maps", "com.example.maps"),
        )
        assertEquals(SuiteApps.installed(apps), SuiteApps.installedForDrawer(apps))
    }

    private fun app(label: String, packageName: String, userId: Long = 0): AppEntry =
        AppEntry(
            key = AppKey(packageName, "$packageName.MainActivity", userId),
            label = label,
            packageName = packageName,
            activityName = "$packageName.MainActivity",
            userId = userId,
            isWorkProfile = userId != 0L,
        )
}
