// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** An optional group on Simple Home only. Membership is keyed by activity and Android profile. */
data class SimpleHomeFolder(val id: String, val name: String, val members: Set<AppKey>)

data class VisibleSimpleHomeFolder(val folder: SimpleHomeFolder, val apps: List<AppEntry>)

data class SimpleHomeGrid(
    val folders: List<VisibleSimpleHomeFolder>,
    val looseApps: List<AppEntry>,
)

/** Compose from current visible entries; neither hidden nor missing apps can appear in a folder. */
fun LauncherSettings.simpleHomeGrid(visibleApps: List<AppEntry>): SimpleHomeGrid {
    val entries = visibleApps.associateBy(AppEntry::key)
    val folders = simpleHomeFolders.mapNotNull { folder ->
        val members = folder.members.mapNotNull(entries::get)
        if (members.isEmpty()) null else VisibleSimpleHomeFolder(folder, members)
    }
    val grouped = folders.flatMap { group -> group.apps.map(AppEntry::key) }.toSet()
    return SimpleHomeGrid(folders, visibleApps.filterNot { it.key in grouped })
}

/** Preserve memberships whose apps were hidden or unavailable when the editor was opened. */
fun LauncherSettings.withSimpleHomeFolder(
    folderId: String,
    name: String,
    editedKeys: Set<AppKey>,
    selectedKeys: Set<AppKey>,
): LauncherSettings {
    val cleanName = name.trim()
    if (cleanName.isEmpty() || cleanName.length > SIMPLE_HOME_FOLDER_NAME_LIMIT) return this
    if (folderId.isBlank() || folderId.length > SIMPLE_HOME_FOLDER_ID_LIMIT) return this
    val existing = simpleHomeFolders.firstOrNull { it.id == folderId }
    val usedByOthers = simpleHomeFolders.asSequence()
        .filterNot { it.id == folderId }.flatMap { it.members.asSequence() }.toSet()
    val savedKeys = (
        existing?.members.orEmpty() - editedKeys + editedKeys.intersect(selectedKeys)
    ) - usedByOthers
    if (existing == null && savedKeys.isEmpty()) return this
    val folder = SimpleHomeFolder(folderId, cleanName, savedKeys)
    val updated = if (existing == null) {
        simpleHomeFolders + folder
    } else {
        simpleHomeFolders.map { if (it.id == folderId) folder else it }
    }
    return copy(simpleHomeFolders = updated)
}

fun LauncherSettings.withoutSimpleHomeFolder(folderId: String): LauncherSettings =
    copy(simpleHomeFolders = simpleHomeFolders.filterNot { it.id == folderId })

const val SIMPLE_HOME_FOLDER_NAME_LIMIT = 48
internal const val SIMPLE_HOME_FOLDER_ID_LIMIT = 64
