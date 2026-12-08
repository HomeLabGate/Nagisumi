// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RolePreferenceTest {
    private val role = AppRole.MUSIC

    @Test
    fun userChoiceWinsOverSuiteApp() {
        val installed = setOf("com.example.player", role.suiteId)
        val chosen = RolePreference.choose(
            role, installed, listOf("com.example.player"), "com.example.player",
        )
        assertEquals("com.example.player", chosen)
    }

    @Test
    fun uninstalledUserChoiceFallsBackToSuiteApp() {
        val chosen = RolePreference.choose(
            role, setOf(role.suiteId), emptyList(), "com.example.gone",
        )
        assertEquals(role.suiteId, chosen)
    }

    @Test
    fun suiteReleaseIdBeatsDebugIdAndSystemCandidates() {
        val installed = setOf(role.suiteDebugId, role.suiteId, "com.example.player")
        val chosen = RolePreference.choose(role, installed, listOf("com.example.player"), null)
        assertEquals(role.suiteId, chosen)
    }

    @Test
    fun suiteDebugIdUsedWhenReleaseMissing() {
        val installed = setOf(role.suiteDebugId, "com.example.player")
        val chosen = RolePreference.choose(role, installed, listOf("com.example.player"), null)
        assertEquals(role.suiteDebugId, chosen)
    }

    @Test
    fun firstInstalledSystemCandidateWins() {
        val installed = setOf("com.example.second")
        val candidates = listOf("com.example.first", "com.example.second")
        val chosen = RolePreference.choose(role, installed, candidates, null)
        assertEquals("com.example.second", chosen)
    }

    @Test
    fun nothingInstalledChoosesNothing() {
        assertNull(RolePreference.choose(role, emptySet(), listOf("com.example.x"), "com.example.y"))
    }

    @Test
    fun everyRoleHasAStableKeyAndSuiteId() {
        assertEquals(8, AppRole.entries.size)
        for (entry in AppRole.entries) {
            assertEquals(entry, AppRole.fromKey(entry.key))
            assertEquals("app.nagisumi.${entry.key}", entry.suiteId)
            assertEquals("${entry.suiteId}.debug", entry.suiteDebugId)
        }
        assertNull(AppRole.fromKey("browser"))
    }

    @Test
    fun defaultAppChoiceRoundTripsThroughCodec() {
        val settings = LauncherSettings().withDefaultApp(AppRole.FILES, "com.example.files")
        val restored = LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(settings))
        assertEquals(mapOf(AppRole.FILES to "com.example.files"), restored.defaultApps)
        val cleared = restored.withDefaultApp(AppRole.FILES, null)
        assertEquals(emptyMap<AppRole, String>(), cleared.defaultApps)
    }
}
