// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleHomeFolderTest {
    private val apps = List(5) { i ->
        val key = AppKey("test.example.app${i / 2}", "Main", (i % 2).toLong())
        AppEntry(key, "Same", key.packageName, key.activityName, key.userId, key.userId != 0L)
    }
    private val keys = apps.map { it.key }
    private val base = LauncherSettings(simpleOrder = keys)
    private val folder = base.withSimpleHomeFolder("folder", "Group", keys.toSet(), keys.take(3))

    @Test
    fun aFolderReplacesTilesWithoutLosingProfileIdentityOrOrder() {
        val result = folder.simpleHomeGrid(apps)
        assertEquals(listOf(keys[0], keys[3], keys[4]), result.tiles.map { it.key })
        assertEquals(keys.take(3), result.folders.getValue(keys[0]).apps.map { it.key })
        assertEquals(folder, LauncherSettingsCodec.decode(LauncherSettingsCodec.encode(folder)))
    }

    @Test
    fun hidingOrDisablingAProfileLeavesOtherMembersAndRestoresSameGroup() {
        val hidden = folder.withHidden(keys[0], true)
        val result = hidden.simpleHomeGrid(apps - apps[1])
        assertEquals(listOf(keys[2]), result.folders.getValue(keys[0]).apps.map { it.key })
        val unhidden = hidden.withHidden(keys[0], false)
        assertEquals(keys.take(3), unhidden.simpleHomeGrid(apps).folders.getValue(keys[0])
            .apps.map { it.key })
    }

    @Test
    fun movingMembersOutOrDissolvingReturnsEveryLooseApp() {
        val after = folder.withSimpleHomeFolder("folder", "Renamed", keys.toSet(),
            listOf(keys[2], keys[0]))
        assertEquals(listOf(keys[2], keys[0]), after.simpleHomeFolders.single().members)
        assertTrue(keys[1] in after.simpleHomeGrid(apps).tiles.map { it.key })
        val empty = after.withSimpleHomeFolder("folder", "Renamed", keys.toSet(), emptyList())
        assertTrue(empty.simpleHomeFolders.isEmpty())
        assertEquals(keys, empty.simpleHomeGrid(apps).tiles.map { it.key })
        assertEquals(keys, folder.withoutSimpleHomeFolder("folder").simpleHomeGrid(apps)
            .tiles.map { it.key })
    }

    @Test
    fun longNameAndDuplicateMembersAreValidated() {
        val longName = "A".repeat(SIMPLE_HOME_FOLDER_NAME_LIMIT)
        val named = folder.withSimpleHomeFolder("folder", longName, keys.toSet(), keys.take(3))
        assertEquals(longName, named.simpleHomeFolders.single().name)
        assertEquals(named, named.withSimpleHomeFolder("folder", longName + "x",
            keys.toSet(), keys.take(3)))
        val second = named.withSimpleHomeFolder("new", "Other", keys.toSet(), keys)
        assertEquals(keys.drop(3), second.simpleHomeFolders.last().members)
    }
}
