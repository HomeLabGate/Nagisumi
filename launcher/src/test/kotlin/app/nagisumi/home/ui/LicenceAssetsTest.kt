// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test

class LicenceAssetsTest {
    @Test
    fun loadsBothNoticesOffTheCallingThread() = runBlocking {
        val caller = Thread.currentThread()
        val read = mutableListOf<String>()
        val texts = loadLicenceAssets { path ->
            assertNotSame(caller, Thread.currentThread())
            read += path
            path.substringAfterLast('/')
        }
        assertEquals(listOf("licenses/GPL-3.0.txt", "licenses/third-party.md"), read)
        assertEquals("GPL-3.0.txt" to "third-party.md", texts)
    }
}
