// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/**
 * A job the launcher can hand to another app. Android has no system role for
 * these, so the launcher resolves each one itself (ARCHITECTURE section 5):
 * the Nagisumi suite app when installed, else the best system handler.
 * [key] is the stable name persisted in settings; [suiteId] is the suite
 * app's release application ID.
 */
enum class AppRole(val key: String, val suiteId: String) {
    FILES("files", "app.nagisumi.files"),
    MUSIC("music", "app.nagisumi.music"),
    GALLERY("gallery", "app.nagisumi.gallery"),
    PLAYER("player", "app.nagisumi.player"),
    NOTES("notes", "app.nagisumi.notes"),
    OFFICE("office", "app.nagisumi.office"),
    FEED("feed", "app.nagisumi.feed"),
    NEARBY("nearby", "app.nagisumi.nearby"),
    ;

    /** The side-by-side debug build of the suite app. */
    val suiteDebugId: String get() = "$suiteId.debug"

    companion object {
        fun fromKey(key: String): AppRole? = entries.firstOrNull { it.key == key }
    }
}

/** Pure choice of which package serves an [AppRole]. */
object RolePreference {
    /**
     * User choice first, then the suite app (release ID before debug ID),
     * then the first installed system candidate. Choices and candidates that
     * are not installed are skipped, so uninstalling an app falls back
     * instead of leaving the role pointing at nothing.
     */
    fun choose(
        role: AppRole,
        installed: Set<String>,
        systemCandidates: List<String>,
        userChoice: String?,
    ): String? {
        if (userChoice != null && userChoice in installed) return userChoice
        if (role.suiteId in installed) return role.suiteId
        if (role.suiteDebugId in installed) return role.suiteDebugId
        return systemCandidates.firstOrNull { it in installed }
    }
}
