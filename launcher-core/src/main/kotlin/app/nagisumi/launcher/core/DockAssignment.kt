// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

enum class DockSurface { Standard, Simple }

/** What a pick will change, using the dock order rather than physical screen coordinates. */
@ConsistentCopyVisibility
data class DockAssignment internal constructor(
    val key: AppKey,
    val destination: Int,
    val source: Int?,
    val displaced: AppKey?,
    val surface: DockSurface,
) {
    val requiresConfirmation: Boolean get() = source != null || displaced != null

    /** Recheck the affected slots in the same transaction that writes the new dock. */
    fun applyTo(settings: LauncherSettings): LauncherSettings =
        if (settings.planDockAssignment(destination, key, surface) == this) {
            settings.withDockSlot(destination, key, surface)
        } else {
            settings
        }
}

fun LauncherSettings.planDockAssignment(
    destination: Int,
    key: AppKey,
    surface: DockSurface = DockSurface.Standard,
): DockAssignment? {
    val slots = dockFor(surface)
    if (destination !in slots.indices || key in hidden || slots[destination] == key) return null
    val source = slots.indexOf(key).takeIf { it >= 0 }
    return DockAssignment(key, destination, source, slots[destination], surface)
}
