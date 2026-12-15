// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleAppLibraryTest {
    private val apps = listOf("Zed", "Alpha", "Alpha", "Notes", "Reader", "Hidden")
        .mapIndexed { index, label ->
            val profile = if (index == 2) 10L else 0L
            val key = AppKey("test.example.app${if (index == 2) 1 else index}", "Main", profile)
            AppEntry(key, label, key.packageName, key.activityName, profile, profile != 0L)
        }
    private val keys = apps.map(AppEntry::key)
    private val settings = LauncherSettings(
        simpleDock = listOf(keys[0], null, null, null),
        simpleOrder = keys,
        hidden = setOf(keys[5]),
    ).withSimpleHomeFolder("folder", "Bundle", keys.toSet(), keys.slice(2..3))

    @Test
    fun libraryContainsOnlyOneOfEachVisibleIdentityIncludingDockAndFolder() {
        val entries = settings.simpleLibrary(apps + apps.first(), Locale.US)
        assertEquals(listOf("Alpha", "Alpha", "Notes", "Reader", "Zed"),
            entries.map { it.entry.label })
        assertEquals(listOf(LibraryLocation.Page, LibraryLocation.Folder, LibraryLocation.Folder,
            LibraryLocation.Page, LibraryLocation.Dock), entries.map { it.location })
        assertEquals(keys.take(5).toSet(), entries.map { it.entry.key }.toSet())
        assertTrue(settings.simpleLibrary(emptyList(), Locale.US).isEmpty())
    }

    @Test
    fun removingAndRestoringPageShortcutDoesNotChangeGlobalVisibilityOrOrder() {
        val removed = settings.withSimplePageShortcut(keys[1], show = false)
        val restoredPreferences = LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(removed))
        assertEquals(settings.hidden, restoredPreferences.hidden)
        assertTrue(keys[1] !in restoredPreferences.simpleHomeGrid(apps).tiles.map(AppEntry::key))
        assertEquals(LibraryLocation.LibraryOnly,
            restoredPreferences.simpleLibrary(apps, Locale.US).first().location)
        assertEquals(settings.simpleHomeGrid(apps),
            restoredPreferences.withSimplePageShortcut(keys[1], true).simpleHomeGrid(apps))
    }

    @Test
    fun disabledProfileRestoresSameFolderAndPinnedMembersAreNotRemovedByPageAction() {
        assertEquals(settings, settings.withSimplePageShortcut(keys[0], show = false))
        assertEquals(settings, settings.withSimplePageShortcut(keys[2], show = false))
        val active = settings.simpleLibrary(apps - apps[2], Locale.US)
        assertTrue(active.none { it.entry.key == keys[2] })
        assertEquals(LibraryLocation.Folder,
            settings.simpleLibrary(apps, Locale.US).first { it.entry.key == keys[2] }.location)
    }
}
