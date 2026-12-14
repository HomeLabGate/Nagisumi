// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.apps

import app.nagisumi.core.contracts.SuiteCatalogApp
import app.nagisumi.core.contracts.SuiteCatalogAsset
import app.nagisumi.core.update.update.InstallState
import app.nagisumi.core.update.update.ReleaseAsset
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import app.nagisumi.core.update.update.Sha256Sums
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

    private fun row(id: String, catalog: Long, installed: Long?): SuiteAppRow {
        val asset = SuiteCatalogAsset("universal", "$id.apk", 10, "ab")
        return SuiteAppRow(
            app = SuiteCatalogApp(id, id, "", catalog, "0.2.0", 1, listOf(asset), "cd"),
            asset = asset,
            installed = installed?.let { InstalledSuiteApp(it, "0.1.0") },
            downloadUrl = "https://api.github.com/x",
        )
    }

    @Test
    fun `Settings keeps an active new install when a refreshed catalog no longer lists it`() {
        val newApp = row("app.nagisumi.notes", 2, null)
        val update = row("app.nagisumi.music", 3, 2)
        val finished = row("app.nagisumi.files", 3, 3)
        val progress = SuiteInstallProgress.Downloading(37)
        val state = SuiteAppsUiState(
            rows = listOf(update, finished),
            installRows = listOf(newApp, update, finished).associateBy { it.app.id },
            installs = mapOf(
                newApp.app.id to progress,
                update.app.id to SuiteInstallProgress.Queued,
                finished.app.id to SuiteInstallProgress.Installed,
            ),
        )
        assertEquals(listOf(newApp to progress), state.settingsInstalls)
        assertEquals(listOf(update), state.updates)
        assertFalse(canStartInstall(newApp, state.installs[newApp.app.id]))
        val reason = SuiteInstallProgress.Failed("Installation canceled")
        val failed = state.copy(installs = state.installs + (newApp.app.id to reason))
        assertEquals(listOf(newApp to reason), failed.settingsInstalls)
        assertTrue(canStartInstall(newApp, failed.installs[newApp.app.id]))
    }

    @Test
    fun `interrupted installer returns failure instead of success`() = runBlocking {
        val failed = InstallState.Failure("Installation canceled")
        var pending = 0
        val result = awaitInstallResult(
            flowOf(InstallState.Writing(10, 10), InstallState.AwaitingUserAction, failed),
        ) { pending += 1 }
        assertEquals(2, pending)
        assertEquals(failed, result)
    }

    @Test
    fun `installer without terminal callback is not installed`() = runBlocking {
        assertNull(awaitInstallResult(flowOf(InstallState.AwaitingUserAction)) {})
        assertEquals(
            InstallState.Success,
            awaitInstallResult(flowOf(InstallState.Committing, InstallState.Success)) {},
        )
    }

    @Test
    fun `updates list only installed apps with newer versions, launcher first`() {
        val launcher = row("app.nagisumi.home", 8, 7)
        val rows = listOf(
            row("app.nagisumi.notes", 3, 2),
            row("app.nagisumi.music", 3, 3),
            row("app.nagisumi.files", 3, null),
        )
        assertEquals(
            listOf("app.nagisumi.home", "app.nagisumi.notes"),
            updateRows(rows, launcher).map { it.app.id },
        )
        assertEquals(
            listOf("app.nagisumi.notes"),
            updateRows(rows, row("app.nagisumi.home", 7, 7)).map { it.app.id },
        )
        assertTrue(updateRows(emptyList(), null).isEmpty())
    }

    @Test
    fun `launcher asset picks abi then universal and matches build type`() {
        fun asset(name: String) = ReleaseAsset(name, "api/$name", "dl/$name", 10)
        val assets = listOf(
            asset("nagisumi-home-0.2.0-universal-release.apk"),
            asset("nagisumi-home-0.2.0-arm64-v8a-release.apk"),
            asset("nagisumi-home-0.2.0-arm64-v8a-debug.apk"),
            asset("nagisumi-notes-0.2.0-arm64-v8a-release.apk"),
            asset("catalog.json"),
        )
        assertEquals(
            "nagisumi-home-0.2.0-arm64-v8a-release.apk",
            pickLauncherAsset(assets, listOf("arm64-v8a"), debugBuild = false)?.name,
        )
        assertEquals(
            "nagisumi-home-0.2.0-universal-release.apk",
            pickLauncherAsset(assets, listOf("x86_64"), debugBuild = false)?.name,
        )
        assertEquals(
            "nagisumi-home-0.2.0-arm64-v8a-debug.apk",
            pickLauncherAsset(assets, listOf("arm64-v8a"), debugBuild = true)?.name,
        )
        assertNull(pickLauncherAsset(assets, listOf("x86_64"), debugBuild = true))
    }

    @Test
    fun `sha256 sums parse and skip malformed lines`() {
        val digest = "a".repeat(64)
        val sums = Sha256Sums.parse(
            "$digest  nagisumi-home-0.2.0-arm64-v8a-release.apk\n" +
                "not-a-digest  other.apk\n\n" +
                "${"B".repeat(64)} *catalog.json\n",
        )
        assertEquals(digest, sums["nagisumi-home-0.2.0-arm64-v8a-release.apk"])
        assertEquals("b".repeat(64), sums["catalog.json"])
        assertEquals(2, sums.size)
    }
}
