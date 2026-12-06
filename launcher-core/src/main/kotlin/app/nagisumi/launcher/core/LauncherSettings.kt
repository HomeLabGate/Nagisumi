// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** Everything the launcher persists about the user's layout and drawer choices. */
data class LauncherSettings(
    val dock: List<AppKey?> = List(DEFAULT_DOCK_SIZE) { null },
    val hidden: Set<AppKey> = emptySet(),
    val renamed: Map<AppKey, String> = emptyMap(),
    val drawerColumns: Int = DEFAULT_COLUMNS,
    val openKeyboardOnDrawer: Boolean = false,
    val dockSize: Int = DEFAULT_DOCK_SIZE,
    val schemaVersion: Int = SCHEMA_VERSION,
) {
    /** The label to show: the user's rename when set, else the system label. */
    fun displayLabel(entry: AppEntry): String = renamed[entry.key] ?: entry.label

    companion object {
        const val SCHEMA_VERSION = 1
        const val DEFAULT_DOCK_SIZE = 4
        const val DEFAULT_COLUMNS = 4
        val DOCK_SIZES = 4..5
        val COLUMN_OPTIONS = 4..5
    }
}
