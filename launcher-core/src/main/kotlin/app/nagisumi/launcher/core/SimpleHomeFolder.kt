// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** Ordered membership by activity and Android profile; no app files are moved. */
data class SimpleHomeFolder(
    val id: String,
    val name: String,
    val members: List<AppKey>,
    val anchor: AppKey? = members.firstOrNull(),
)

data class VisibleSimpleHomeFolder(val folder: SimpleHomeFolder, val apps: List<AppEntry>)

/** The folder occupies its earliest member's tile in the saved order. */
data class SimpleHomeGrid(
    val tiles: List<AppEntry>,
    val folders: Map<AppKey, VisibleSimpleHomeFolder>,
)

fun LauncherSettings.simpleHomeGrid(visibleApps: List<AppEntry>): SimpleHomeGrid {
    val pins = dockFor(DockSurface.Simple).filterNotNull().toSet()
    val entries = visibleApps.filterNot { it.key in pins || it.key in hidden }
        .associateBy(AppEntry::key)
    val order = SimpleAppOrder.append(
        simpleOrder, entries.keys.toList() + simpleHomeFolders.flatMap { it.members },
    )
    val rank = order.withIndex().associate { it.value to it.index }
    val folders = simpleHomeFolders.mapNotNull { folder ->
        val visible = folder.members.mapNotNull(entries::get)
        if (visible.isEmpty()) return@mapNotNull null
        // Keep the position even if the earliest member is temporarily unavailable or hidden.
        val anchor = folder.anchor?.takeIf { it in folder.members && it !in pins }
            ?: folder.members.filterNot(pins::contains).minByOrNull {
            rank[it] ?: Int.MAX_VALUE
        } ?: return@mapNotNull null
        anchor to VisibleSimpleHomeFolder(folder, visible)
    }.toMap()
    val grouped = folders.values.flatMap { it.apps.map(AppEntry::key) }.toSet()
    val tiles = order.mapNotNull { key ->
        val folder = folders[key]
        if (folder != null) {
            AppEntry(key, folder.folder.name, key.packageName, key.activityName, key.userId, false)
        } else {
            entries[key]?.takeUnless { key in grouped || key in simpleOffPage }
        }
    }
    return SimpleHomeGrid(tiles, folders)
}

/** Preserve invisible members and reject duplicate membership using the latest settings. */
fun LauncherSettings.withSimpleHomeFolder(
    id: String, name: String, edited: Set<AppKey>, selected: List<AppKey>,
): LauncherSettings {
    val clean = name.trim()
    if (!validSimpleFolder(id, clean)) return this
    val current = simpleHomeFolders.firstOrNull { it.id == id }
    val elsewhere = simpleHomeFolders.filterNot { it.id == id }.flatMap { it.members }.toSet()
    val picks = selected.distinct().filter { it in edited && it !in elsewhere }
    if (current == null && picks.size < 2) return this
    val existing = current?.members.orEmpty().filter { it !in edited || it in picks }
    val updated = SimpleAppOrder.merge(existing, picks, picks)
    if (updated.isEmpty()) return withoutSimpleHomeFolder(id)
    val anchor = current?.anchor?.takeIf { it in updated } ?: updated.firstOrNull()
    val folder = SimpleHomeFolder(id, clean, updated, anchor)
    return copy(simpleHomeFolders = if (current == null) simpleHomeFolders + folder
    else simpleHomeFolders.map { if (it.id == id) folder else it })
}

fun LauncherSettings.withoutSimpleHomeFolder(id: String): LauncherSettings =
    copy(simpleHomeFolders = simpleHomeFolders.filterNot { it.id == id })

const val SIMPLE_HOME_FOLDER_NAME_LIMIT = 48

internal fun validSimpleFolder(id: String, name: String): Boolean =
    id.isNotBlank() && id.length <= 64 &&
        name.length in 1..SIMPLE_HOME_FOLDER_NAME_LIMIT && name.none(Char::isISOControl)
