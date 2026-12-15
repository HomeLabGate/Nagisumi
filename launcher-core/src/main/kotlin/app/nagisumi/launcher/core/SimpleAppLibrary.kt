// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import java.util.Locale

enum class LibraryLocation { Page, LibraryOnly, Dock, Folder }

data class LibraryApp(val entry: AppEntry, val location: LibraryLocation)

fun LauncherSettings.simpleLibrary(
    apps: List<AppEntry>, locale: Locale,
): List<LibraryApp> {
    val pins = dockFor(DockSurface.Simple).filterNotNull().toSet()
    val folderMembers = simpleHomeFolders.flatMap { it.members }.toSet()
    return AppOrdering.sort(
        apps.filterNot { it.key in hidden }.distinctBy(AppEntry::key), locale,
    ).map { app ->
        val location = when (app.key) {
            in pins -> LibraryLocation.Dock
            in folderMembers -> LibraryLocation.Folder
            in simpleOffPage -> LibraryLocation.LibraryOnly
            else -> LibraryLocation.Page
        }
        LibraryApp(app, location)
    }
}

fun LauncherSettings.withSimplePageShortcut(key: AppKey, show: Boolean): LauncherSettings {
    if (key in hidden || key in dockFor(DockSurface.Simple) ||
        simpleHomeFolders.any { key in it.members }
    ) return this
    return copy(simpleOffPage = if (show) simpleOffPage - key else simpleOffPage + key)
}
