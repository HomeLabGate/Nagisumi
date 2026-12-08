// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.apps

import java.io.IOException
import org.junit.Assert.assertEquals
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
}
