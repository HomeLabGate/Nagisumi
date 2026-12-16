// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** How app icons are drawn: as shipped, monochrome themed, or from an icon pack. */
enum class IconStyle {
    SYSTEM,
    THEMED,
    PACK,
}

enum class NotificationBadgeMode { OFF, DOT, COUNT }

/** Everything the launcher persists about the user's layout and drawer choices. */
data class LauncherSettings(
    val dock: List<AppKey?> = List(DEFAULT_DOCK_SIZE) { null },
    val hidden: Set<AppKey> = emptySet(),
    val renamed: Map<AppKey, String> = emptyMap(),
    val drawerColumns: Int = DEFAULT_COLUMNS,
    val openKeyboardOnDrawer: Boolean = false,
    /** Show installed Nagisumi suite apps as a row at the top of the drawer. */
    val showSuiteAppsInDrawer: Boolean = true,
    val dockSize: Int = DEFAULT_DOCK_SIZE,
    /** Set once default apps were placed, so an emptied dock is not refilled on next start. */
    val dockInitialized: Boolean = false,
    /** The user closed the "make Nagisumi your home screen" card. */
    val homePromptDismissed: Boolean = false,
    /** First-run onboarding finished (or was skipped); it is shown only once. */
    val onboardingDone: Boolean = false,
    /** AppWidgetHost ids shown on the widgets page, top to bottom. */
    val widgets: List<Int> = emptyList(),
    val widgetHeights: Map<Int, Int> = emptyMap(),
    /** The user's own pick per role; roles absent here resolve automatically. */
    val defaultApps: Map<AppRole, String> = emptyMap(),
    /** Icon style chosen in Settings → Look; [iconPackPackage] set only for PACK. */
    val iconStyle: IconStyle = IconStyle.SYSTEM,
    val iconPackPackage: String? = null,
    /** Show all visible apps on Home instead of the clock and drawer layout. */
    val simpleHome: Boolean = false,
    val simpleHomeLabels: Boolean = true,
    val doubleTapLock: Boolean = false,
    val notificationBadges: NotificationBadgeMode = NotificationBadgeMode.OFF,
    /** Null until Simple Home first takes a snapshot of Standard's favorites. */
    val simpleDock: List<AppKey?>? = null,
    /** Fixed Simple Home order by activity and user profile. */
    val simpleOrder: List<AppKey> = emptyList(),
    val simpleHomeFolders: List<SimpleHomeFolder> = emptyList(),
    /** Library-only shortcuts, distinct from the global hidden-app set. */
    val simpleOffPage: Set<AppKey> = emptySet(),
    val schemaVersion: Int = SCHEMA_VERSION,
) {
    /** The label to show: the user's rename when set, else the system label. */
    fun displayLabel(entry: AppEntry): String = renamed[entry.key] ?: entry.label

    fun withHidden(key: AppKey, hide: Boolean): LauncherSettings = copy(
        hidden = if (hide) hidden + key else hidden - key,
        // A hidden app must not linger in the dock.
        dock = if (hide) dock.map { if (it == key) null else it } else dock,
        simpleDock = if (hide) simpleDock?.map { if (it == key) null else it } else simpleDock,
    )

    /** Blank names reset to the system label. */
    fun withRename(key: AppKey, name: String?): LauncherSettings {
        val clean = name?.trim().orEmpty()
        return copy(renamed = if (clean.isEmpty()) renamed - key else renamed + (key to clean))
    }

    fun dockFor(surface: DockSurface): List<AppKey?> = when (surface) {
        DockSurface.Standard -> dock
        DockSurface.Simple -> simpleDock ?: dock.filterNotNull().filterNot(hidden::contains)
            .distinct().let { keys -> List(DEFAULT_DOCK_SIZE) { keys.getOrNull(it) } }
    }

    fun withInitialSimpleDock(): LauncherSettings =
        if (simpleHome && simpleDock == null && dockInitialized) {
            copy(simpleDock = dockFor(DockSurface.Simple))
        } else {
            this
        }

    val hasFreeDockSlot: Boolean get() = dock.any { it == null }

    /** Puts [key] in the first empty slot; unchanged when full or already docked. */
    fun withDockAdd(key: AppKey, surface: DockSurface = DockSurface.Standard): LauncherSettings {
        val slots = dockFor(surface)
        if (key in slots || key in hidden) return this
        val slot = slots.indexOfFirst { it == null }
        return if (slot < 0) this else withDockSlot(slot, key, surface)
    }

    fun withDockRemove(
        key: AppKey, surface: DockSurface = DockSurface.Standard,
    ): LauncherSettings {
        val slots = dockFor(surface)
        if (key !in slots) return this
        return withDockSlots(surface, slots.map { if (it == key) null else it })
    }

    private fun withDockSlots(surface: DockSurface, slots: List<AppKey?>) = when (surface) {
        DockSurface.Standard -> copy(dock = slots)
        DockSurface.Simple -> copy(simpleDock = slots)
    }

    /** First-run fill: [defaults] go to the first slots, then the dock counts as initialised. */
    fun withDefaultDock(defaults: List<AppKey>): LauncherSettings {
        if (dockInitialized) return this
        val slots = List(dock.size) { defaults.distinct().getOrNull(it) }
        return copy(dock = slots, dockInitialized = true)
    }

    fun withOnboardingDone(): LauncherSettings =
        if (onboardingDone) this else copy(onboardingDone = true)

    fun withWidgetAdded(id: Int): LauncherSettings =
        if (id in widgets) this else copy(widgets = widgets + id)

    fun withWidgetRemoved(id: Int): LauncherSettings =
        copy(widgets = widgets - id, widgetHeights = widgetHeights - id)

    fun withWidgetHeight(id: Int, heightDp: Int?): LauncherSettings {
        if (id !in widgets) return this
        return copy(widgetHeights = if (heightDp != null && heightDp > 0) {
            widgetHeights + (id to heightDp)
        } else widgetHeights - id)
    }

    /** Sets the user's pick for [role]; null returns the role to automatic. */
    fun withDefaultApp(role: AppRole, packageName: String?): LauncherSettings = copy(
        defaultApps = if (packageName == null) {
            defaultApps - role
        } else {
            defaultApps + (role to packageName)
        },
    )

    /** Picks an icon style; a pack choice without a package falls back to system. */
    fun withIconStyle(style: IconStyle, packPackage: String? = null): LauncherSettings =
        if (style == IconStyle.PACK && packPackage.isNullOrBlank()) {
            copy(iconStyle = IconStyle.SYSTEM, iconPackPackage = null)
        } else {
            copy(
                iconStyle = style,
                iconPackPackage = packPackage.takeIf { style == IconStyle.PACK },
            )
        }

    /** Grows with empty slots or drops trailing ones; out-of-range sizes are ignored. */
    fun withDockSize(size: Int): LauncherSettings {
        if (size !in DOCK_SIZES || size == dockSize) return this
        val slots = List(size) { dock.getOrNull(it) }
        return copy(dock = slots, dockSize = size)
    }

    /** Fills one specific empty or occupied slot (used by "pick for dock"). */
    fun withDockSlot(
        slot: Int,
        key: AppKey,
        surface: DockSurface = DockSurface.Standard,
    ): LauncherSettings {
        val slots = dockFor(surface)
        if (slot !in slots.indices || key in hidden) return this
        val cleared = slots.map { if (it == key) null else it }
        return withDockSlots(surface, cleared.toMutableList().also { it[slot] = key })
    }

    companion object {
        const val SCHEMA_VERSION = 1
        const val DEFAULT_DOCK_SIZE = 4
        const val DEFAULT_COLUMNS = 4
        val DOCK_SIZES = 4..5
        val COLUMN_OPTIONS = 4..5
    }
}
