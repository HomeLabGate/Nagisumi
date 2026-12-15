// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.content.Intent
import app.nagisumi.home.ui.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LauncherEntryRequestTest {
    @Test fun lookActionIgnoresAnUnrelatedRouteExtra() {
        assertEquals(LauncherEntry.Look, launcherEntry(ACTION_OPEN_LOOK, false, Routes.VOICE))
        assertNull(launcherEntry(Intent.ACTION_MAIN, false, Routes.LOOK))
    }

    @Test fun homeRequiresMainAndHomeCategory() {
        assertEquals(LauncherEntry.Desktop, launcherEntry(Intent.ACTION_MAIN, true, null))
        assertNull(launcherEntry(Intent.ACTION_MAIN, false, null))
        assertNull(launcherEntry(Intent.ACTION_VIEW, true, null))
    }

    @Test fun explicitVoiceRouteStillWorks() {
        assertEquals(LauncherEntry.Voice, launcherEntry(Intent.ACTION_MAIN, false, Routes.VOICE))
        assertEquals(LauncherEntry.Desktop, launcherEntry(Intent.ACTION_MAIN, true, Routes.VOICE))
        assertNull(launcherEntry(Intent.ACTION_VIEW, false, Routes.SETTINGS))
    }

    @Test fun identicalHomeIntentsCanBeConsumedSeparately() {
        assertNotEquals(
            LauncherEntryRequest(1, LauncherEntry.Desktop),
            LauncherEntryRequest(2, LauncherEntry.Desktop),
        )
    }
}
