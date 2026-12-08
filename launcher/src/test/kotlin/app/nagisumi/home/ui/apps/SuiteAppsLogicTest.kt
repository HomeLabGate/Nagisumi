// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.apps

import app.nagisumi.core.contracts.SuiteCatalogApp
import app.nagisumi.core.contracts.SuiteCatalogAsset
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuiteAppsLogicTest {

    @Test
    fun `not installed when package is missing`() {
        assertEquals(SuiteInstallState.NOT_INSTALLED, suiteInstallState(12, null))
    }

    @Test
    fun `installed when catalog version is not newer`() {
        val installed = InstalledSuiteApp(versionCode = 12, versionName = "0.1.0")
        assertEquals(SuiteInstallState.INSTALLED, suiteInstallState(12, installed))
        assertEquals(SuiteInstallState.INSTALLED, suiteInstallState(11, installed))
    }

    @Test
    fun `update available when catalog version is newer`() {
        val installed = InstalledSuiteApp(versionCode = 12, versionName = "0.1.0")
        assertEquals(SuiteInstallState.UPDATE_AVAILABLE, suiteInstallState(13, installed))
    }

    @Test
    fun `404 means no release yet, other failures are unreachable`() {
        assertEquals(
            SuiteCatalogError.NO_RELEASE,
            suiteCatalogError(IOException("GitHub answered HTTP 404")),
        )
        assertEquals(
            SuiteCatalogError.UNREACHABLE,
            suiteCatalogError(IOException("GitHub answered HTTP 500")),
        )
        assertEquals(
            SuiteCatalogError.UNREACHABLE,
            suiteCatalogError(IOException("Unable to resolve host")),
        )
    }

    @Test
    fun `download percent clamps and needs a known total`() {
        assertEquals(0, downloadPercent(0, 200))
        assertEquals(50, downloadPercent(100, 200))
        assertEquals(100, downloadPercent(300, 200))
        assertNull(downloadPercent(100, 0))
        assertNull(downloadPercent(100, -1))
    }

    @Test
    fun `install starts only for idle downloadable rows`() {
        val asset = SuiteCatalogAsset("arm64-v8a", "notes.apk", 10, "ab")
        val app = SuiteCatalogApp(
            id = "app.nagisumi.notes",
            name = "Notes",
            summary = "",
            versionCode = 2,
            versionName = "0.2.0",
            minLauncherVersion = 1,
            assets = listOf(asset),
            certSha256 = "cd",
        )
        val row = SuiteAppRow(app, asset, null, "https://api.github.com/x")
        assertTrue(canStartInstall(row, null))
        assertTrue(canStartInstall(row, SuiteInstallProgress.Failed("nope")))
        assertFalse(canStartInstall(row, SuiteInstallProgress.Queued))
        assertFalse(canStartInstall(row, SuiteInstallProgress.Downloading(10)))
        assertFalse(canStartInstall(row.copy(asset = null), null))
        assertFalse(canStartInstall(row.copy(downloadUrl = null), null))
        val installed = row.copy(installed = InstalledSuiteApp(2, "0.2.0"))
        assertFalse(canStartInstall(installed, null))
    }
}
