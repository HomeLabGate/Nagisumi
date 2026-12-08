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
