// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** JSON encoding of [LauncherSettings]; bad input never throws, it yields defaults. */
object LauncherSettingsCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Serializable
    private data class StoredFolder(
        val id: String = "",
        val name: String = "",
        val members: List<String> = emptyList(),
        val anchor: String? = null,
    )

    @Serializable
    private data class Stored(
        val dock: List<String?> = emptyList(),
        val hidden: List<String> = emptyList(),
        val renamed: Map<String, String> = emptyMap(),
        val drawerColumns: Int = LauncherSettings.DEFAULT_COLUMNS,
        val openKeyboardOnDrawer: Boolean = false,
        val showSuiteAppsInDrawer: Boolean = true,
        val dockSize: Int = LauncherSettings.DEFAULT_DOCK_SIZE,
        val dockInitialized: Boolean = false,
        val homePromptDismissed: Boolean = false,
        val onboardingDone: Boolean = false,
        val widgets: List<Int> = emptyList(),
        val widgetHeights: Map<Int, Int> = emptyMap(),
        val defaultApps: Map<String, String> = emptyMap(),
        val iconStyle: String = IconStyle.SYSTEM.name,
        val iconPackPackage: String? = null,
        val simpleHome: Boolean = false,
        val simpleHomeLabels: Boolean = true,
        val doubleTapLock: Boolean = false,
        val notificationBadges: String = NotificationBadgeMode.OFF.name,
        val simpleDock: List<String?>? = null,
        val simpleOrder: List<String> = emptyList(),
        val simpleHomeFolders: List<StoredFolder> = emptyList(),
        val simpleOffPage: List<String> = emptyList(),
        val schemaVersion: Int = LauncherSettings.SCHEMA_VERSION,
    )

    fun encode(settings: LauncherSettings): String = json.encodeToString(
        Stored.serializer(),
        Stored(
            dock = settings.dock.map { it?.serialize() },
            hidden = settings.hidden.map { it.serialize() },
            renamed = settings.renamed.mapKeys { it.key.serialize() },
            drawerColumns = settings.drawerColumns,
            openKeyboardOnDrawer = settings.openKeyboardOnDrawer,
            showSuiteAppsInDrawer = settings.showSuiteAppsInDrawer,
            dockSize = settings.dockSize,
            dockInitialized = settings.dockInitialized,
            homePromptDismissed = settings.homePromptDismissed,
            onboardingDone = settings.onboardingDone,
            widgets = settings.widgets,
            widgetHeights = settings.widgetHeights,
            defaultApps = settings.defaultApps.mapKeys { it.key.key },
            iconStyle = settings.iconStyle.name,
            iconPackPackage = settings.iconPackPackage,
            simpleHome = settings.simpleHome,
            simpleHomeLabels = settings.simpleHomeLabels,
            doubleTapLock = settings.doubleTapLock,
            notificationBadges = settings.notificationBadges.name,
            simpleDock = settings.simpleDock?.map { it?.serialize() },
            simpleOrder = settings.simpleOrder.map(AppKey::serialize),
            simpleHomeFolders = settings.simpleHomeFolders.map {
                StoredFolder(it.id, it.name, it.members.map(AppKey::serialize), it.anchor?.serialize())
            },
            simpleOffPage = settings.simpleOffPage.map(AppKey::serialize),
            schemaVersion = settings.schemaVersion,
        ),
    )

    fun decode(text: String?): LauncherSettings {
        if (text.isNullOrBlank()) return LauncherSettings()
        val stored = runCatching { json.decodeFromString(Stored.serializer(), text) }
            .getOrNull() ?: return LauncherSettings()
        val size = stored.dockSize.takeIf { it in LauncherSettings.DOCK_SIZES }
            ?: LauncherSettings.DEFAULT_DOCK_SIZE
        // Malformed keys are dropped so one bad entry cannot break the whole home screen.
        val dock = List(size) { index -> stored.dock.getOrNull(index)?.let(AppKey::parse) }
        val hidden = stored.hidden.mapNotNull(AppKey::parse).toSet()
        val seen = mutableSetOf<AppKey>()
        val simpleDock = stored.simpleDock?.let { keys ->
            List(LauncherSettings.DEFAULT_DOCK_SIZE) { index ->
                keys.getOrNull(index)?.let(AppKey::parse)
                    ?.takeIf { it !in hidden && seen.add(it) }
            }
        }
        return LauncherSettings(
            dock = dock,
            hidden = hidden,
            renamed = stored.renamed.mapNotNull { (key, label) ->
                AppKey.parse(key)?.let { it to label }
            }.toMap(),
            drawerColumns = stored.drawerColumns.takeIf { it in LauncherSettings.COLUMN_OPTIONS }
                ?: LauncherSettings.DEFAULT_COLUMNS,
            openKeyboardOnDrawer = stored.openKeyboardOnDrawer,
            showSuiteAppsInDrawer = stored.showSuiteAppsInDrawer,
            simpleHome = stored.simpleHome,
            simpleHomeLabels = stored.simpleHomeLabels,
            doubleTapLock = stored.doubleTapLock,
            notificationBadges = NotificationBadgeMode.entries
                .firstOrNull { it.name == stored.notificationBadges } ?: NotificationBadgeMode.OFF,
            simpleDock = simpleDock,
            simpleOrder = stored.simpleOrder.mapNotNull(AppKey::parse).distinct(),
            simpleHomeFolders = decodeFolders(stored.simpleHomeFolders),
            simpleOffPage = stored.simpleOffPage.mapNotNull(AppKey::parse).toSet(),
            dockSize = size,
            dockInitialized = stored.dockInitialized,
            homePromptDismissed = stored.homePromptDismissed,
            onboardingDone = stored.onboardingDone,
            widgets = stored.widgets.distinct(),
            widgetHeights = stored.widgetHeights.filter { (id, height) ->
                id in stored.widgets && height > 0
            },
            // Unknown role keys are dropped, like malformed app keys above.
            defaultApps = stored.defaultApps.mapNotNull { (key, pkg) ->
                AppRole.fromKey(key)?.let { it to pkg }
            }.toMap(),
            // Unknown styles and pack choices without a package fall back to system.
            iconStyle = IconStyle.entries.firstOrNull { it.name == stored.iconStyle }
                ?.takeUnless { it == IconStyle.PACK && stored.iconPackPackage.isNullOrBlank() }
                ?: IconStyle.SYSTEM,
            iconPackPackage = stored.iconPackPackage
                ?.takeIf { stored.iconStyle == IconStyle.PACK.name && it.isNotBlank() },
        )
    }
    private fun decodeFolders(items: List<StoredFolder>): List<SimpleHomeFolder> {
        val ids = mutableSetOf<String>()
        val keys = mutableSetOf<AppKey>()
        return items.mapNotNull { item ->
            val name = item.name.trim()
            if (!validSimpleFolder(item.id, name) || !ids.add(item.id)) return@mapNotNull null
            val members = item.members.mapNotNull(AppKey::parse).filter(keys::add)
            val anchor = item.anchor?.let(AppKey::parse)?.takeIf { it in members }
                ?: members.firstOrNull()
            if (members.isEmpty()) null else SimpleHomeFolder(item.id, name, members, anchor)
        }
    }
}
