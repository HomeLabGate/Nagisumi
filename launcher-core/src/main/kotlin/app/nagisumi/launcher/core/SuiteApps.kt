// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** Finds the installed Nagisumi suite apps among the launcher-visible apps. */
object SuiteApps {
    /**
     * One entry per role, in role order, personal profile only. The release
     * build wins over the side-by-side debug build when both are installed.
     */
    fun installed(apps: List<AppEntry>): List<AppEntry> = AppRole.entries.mapNotNull { role ->
        apps.firstOrNull { it.packageName == role.suiteId && !it.isWorkProfile }
            ?: apps.firstOrNull { it.packageName == role.suiteDebugId && !it.isWorkProfile }
    }

    /**
     * Drawer presentation only: show the installed Kakehashi companion alongside the suite.
     * It is not a role handler or a package distributed by the Nagisumi installer.
     */
    fun installedForDrawer(apps: List<AppEntry>): List<AppEntry> {
        val suite = installed(apps)
        val kakehashi = apps.firstOrNull {
            it.packageName == KAKEHASHI_PACKAGE && !it.isWorkProfile
        }
        return if (kakehashi != null) suite + kakehashi else suite
    }

    private const val KAKEHASHI_PACKAGE = "app.nagisumi.kakehashi"
}
