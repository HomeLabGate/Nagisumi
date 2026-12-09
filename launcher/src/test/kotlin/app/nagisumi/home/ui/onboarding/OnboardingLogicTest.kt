// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.onboarding

import app.nagisumi.core.contracts.SuiteCatalogApp
import app.nagisumi.core.contracts.SuiteCatalogAsset
import app.nagisumi.home.ui.apps.SuiteAppRow
import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingLogicTest {

    private fun row(id: String, sizeBytes: Long): SuiteAppRow {
        val asset = SuiteCatalogAsset("arm64-v8a", "$id.apk", sizeBytes, "ab")
        val app = SuiteCatalogApp(
            id = id,
            name = id,
            summary = "",
            versionCode = 1,
            versionName = "0.1.0",
            minLauncherVersion = 1,
            assets = listOf(asset),
            certSha256 = "cd",
        )
        return SuiteAppRow(app, asset, null, "https://api.github.com/x")
    }

    @Test
    fun `steps walk forward and back without leaving the ends`() {
        assertEquals(OnboardingStep.SET_HOME, OnboardingStep.WELCOME.next())
        assertEquals(OnboardingStep.CHOOSE_APPS, OnboardingStep.SET_HOME.next())
        assertEquals(OnboardingStep.VOICE, OnboardingStep.CHOOSE_APPS.next())
        assertEquals(OnboardingStep.DONE, OnboardingStep.VOICE.next())
        assertEquals(OnboardingStep.DONE, OnboardingStep.DONE.next())
        assertEquals(OnboardingStep.WELCOME, OnboardingStep.WELCOME.previous())
        assertEquals(OnboardingStep.VOICE, OnboardingStep.DONE.previous())
    }

    @Test
    fun `nothing is pre-checked and toggling only touches selectable rows`() {
        var selected = emptySet<String>()
        selected = toggleOnboardingSelection(selected, "notes", selectable = true)
        assertEquals(setOf("notes"), selected)
        selected = toggleOnboardingSelection(selected, "music", selectable = false)
        assertEquals(setOf("notes"), selected)
        selected = toggleOnboardingSelection(selected, "notes", selectable = true)
        assertEquals(emptySet<String>(), selected)
    }

    @Test
    fun `total size sums only the picked apps`() {
        val rows = listOf(row("notes", 10), row("music", 25), row("files", 7))
        assertEquals(0L, selectedSuiteTotalBytes(rows, emptySet()))
        assertEquals(35L, selectedSuiteTotalBytes(rows, setOf("notes", "music")))
        assertEquals(
            listOf("notes", "files"),
            selectedSuiteRows(rows, setOf("files", "notes")).map { it.app.id },
        )
    }
}
