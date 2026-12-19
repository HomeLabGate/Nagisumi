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
     * Drawer presentation only: the suite plus installed companion apps the
     * ROM ships as system citizens. Companions are not role handlers and are
     * not distributed by the Nagisumi installer; each is shown under its
     * Nagisumi name and launches its own activity unchanged.
     */
    fun installedForDrawer(apps: List<AppEntry>): List<AppEntry> {
        val companions = COMPANIONS.mapNotNull { companion ->
            apps.firstOrNull {
                it.packageName == companion.packageName && !it.isWorkProfile
            }?.copy(label = companion.label)
        }
        return installed(apps) + companions
    }

    /** Package of the terminal engine the ROM preinstalls (Termux, GPLv3). */
    const val TERMINAL_PACKAGE = "com.termux"

    /** Nagisumi name for the terminal entry point. */
    const val TERMINAL_LABEL = "Terminal"

    private data class Companion(val packageName: String, val label: String)

    private val COMPANIONS = listOf(
        Companion(TERMINAL_PACKAGE, TERMINAL_LABEL),
    )
}
