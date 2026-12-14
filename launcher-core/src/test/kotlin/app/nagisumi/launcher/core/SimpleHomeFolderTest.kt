// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleHomeFolderTest {
    private val reader = AppKey("com.example.reader", "com.example.reader.Main", 0)
    private val workReader = reader.copy(userId = 10)
    private val music = AppKey("com.example.music", "com.example.music.Main", 0)

    @Test
    fun folderRoundTripsAndLegacySettingsHaveNoFolders() {
        val settings = LauncherSettings()
            .withSimpleHomeFolder("media", " Music ", setOf(music), setOf(music))
        val stored = LauncherSettingsCodec.encode(settings)
        assertEquals(settings, LauncherSettingsCodec.decode(stored))
        assertEquals("Music", settings.simpleHomeFolders.single().name)
        val legacy = LauncherSettingsCodec.decode("""{"simpleHome":true}""")
        assertTrue(legacy.simpleHomeFolders.isEmpty())
    }

    @Test
    fun liveGridHonorsRenamesAndVisibilityWithoutChangingProfileIdentity() {
        val settings = LauncherSettings()
            .withSimpleHomeFolder("books", "Books", setOf(reader, music), setOf(reader, music))
        val visible = listOf(entry(reader, "Renamed"), entry(workReader, "Work Reader"))
        val grid = settings.simpleHomeGrid(visible)
        assertEquals(listOf("Renamed"), grid.folders.single().apps.map(AppEntry::label))
        assertEquals(listOf(workReader), grid.looseApps.map(AppEntry::key))
        assertTrue(settings.simpleHomeGrid(listOf(visible[1])).folders.isEmpty())
    }

    @Test
    fun editsKeepUnavailableMembersAndDeletionReleasesAppsWithoutTouchingLayout() {
        val initial = LauncherSettings(
            dock = listOf(reader, null, null, null),
            widgets = listOf(4),
        )
        val originals = setOf(reader, music)
        val grouped = initial.withSimpleHomeFolder("media", "Media", originals, originals)
        val changed = grouped.withSimpleHomeFolder("media", "Quiet", setOf(reader), emptySet())
        assertEquals(setOf(music), changed.simpleHomeFolders.single().members)
        val apps = listOf(entry(reader, "Book"), entry(music, "Music"))
        assertEquals(listOf(reader), changed.simpleHomeGrid(apps).looseApps.map(AppEntry::key))
        val deleted = changed.withoutSimpleHomeFolder("media")
        assertEquals(apps, deleted.simpleHomeGrid(apps).looseApps)
        assertEquals(initial, deleted)
    }

    @Test
    fun aSecondFolderCannotSilentlyMoveExistingMembers() {
        val apps = setOf(reader, music)
        val first = LauncherSettings().withSimpleHomeFolder("one", "Books", apps, setOf(reader))
        val second = first.withSimpleHomeFolder("two", "Music", apps, apps)
        val members = second.simpleHomeFolders.map { it.members }
        assertEquals(listOf(setOf(reader), setOf(music)), members)
    }

    @Test
    fun codecDropsMalformedAndDuplicateMembershipAndFolderIds() {
        val encoded = """
            {"simpleHomeFolders":[
              {"id":"one","name":"Books","members":["bad","${reader.serialize()}"]},
              {"id":"one","name":"Duplicate","members":["${music.serialize()}"]},
              {"id":"two","name":"Music","members":[
                "${reader.serialize()}","${music.serialize()}"
              ]},
              {"id":"   ","name":"Invalid","members":[]}
            ]}
        """.trimIndent()
        val folders = LauncherSettingsCodec.decode(encoded).simpleHomeFolders
        assertEquals(listOf("one", "two"), folders.map { it.id })
        assertEquals(listOf(setOf(reader), setOf(music)), folders.map { it.members })
    }

    private fun entry(key: AppKey, label: String) = AppEntry(
        key,
        label,
        key.packageName,
        key.activityName,
        key.userId,
        isWorkProfile = key.userId != 0L,
    )
}
