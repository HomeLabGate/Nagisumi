// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageVersionsTest {
    private val personal = AppKey("example.app", "example.app.Main", 0L)
    private val work = personal.copy(userId = 17L)
    private val pack = ProfilePackage("example.pack", 0L)

    @Test
    fun replacementRefreshesOnlyTheAffectedProfileWithTheSameLabelAndComponent() {
        val entries = listOf(personal, work).map {
            AppEntry(it, "Same label", it.packageName, it.activityName, it.userId, it == work)
        }
        val before = PackageVersions()
        val after = before.advance(setOf(personal.profilePackage))
        assertEquals(entries, entries.map { it.copy() })
        val packageKey = personal.profilePackage
        assertNotEquals(before.revision(packageKey), after.revision(packageKey))
        assertEquals(before.revision(work.profilePackage), after.revision(work.profilePackage))
        assertEquals(before.revision(pack), after.revision(pack))
    }

    @Test
    fun packReplacementChangesThePackGenerationNotTheAppGeneration() {
        val before = PackageVersions().advance(setOf(personal.profilePackage))
        val after = before.advance(setOf(pack))
        val packageKey = personal.profilePackage
        assertEquals(before.revision(packageKey), after.revision(packageKey))
        assertNotEquals(before.revision(pack), after.revision(pack))
    }

    @Test
    fun uninstallAndReinstallNeverReuseAnInFlightDecodeGeneration() {
        val added = PackageVersions().advance(setOf(personal.profilePackage))
        val removed = added.advance(setOf(personal.profilePackage))
        val reinstalled = removed.advance(setOf(personal.profilePackage))
        val key = personal.profilePackage
        assertTrue(added.revision(key) < removed.revision(key))
        assertTrue(removed.revision(key) < reinstalled.revision(key))
    }

    @Test
    fun profileWideRefreshCannotResurrectAnOldIconOrPack() {
        val before = PackageVersions().advance(setOf(work.profilePackage))
        val after = before.advance(emptySet())
        for (target in listOf(personal.profilePackage, work.profilePackage, pack)) {
            assertTrue(before.revision(target) < after.revision(target))
        }
    }

    @Test
    fun packRasterDecodeIsBoundedBeforeRendering() {
        assertEquals(1, iconRasterSampleSize(512))
        assertEquals(2, iconRasterSampleSize(513))
        assertEquals(4, iconRasterSampleSize(1_537))
        assertEquals(4_194_304, iconRasterSampleSize(Int.MAX_VALUE))
    }
}
