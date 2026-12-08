// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.models

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class VerifiedDownloaderTest {
    @get:Rule val tmp = TemporaryFolder()
    private val server = MockWebServer()
    private val bytes = ByteArray(300_000) { (it % 251).toByte() }
    private val sha = VerifiedDownloader.sha256Hex(bytes)

    @Before fun start() {
        server.enqueue(MockResponse().setBody(Buffer().write(bytes)))
        server.start()
    }

    @After fun stop() = server.shutdown()

    private fun url() = server.url("/model.bin").toString()

    @Test fun matchingHashDownloadsToTarget() = runBlocking {
        val target = File(tmp.newFolder("dl"), "model.bin")
        var progress = 0L
        val actual = VerifiedDownloader().download(url(), sha, target) { progress = it }
        assertEquals(sha, actual)
        assertArrayEquals(bytes, target.readBytes())
        assertEquals(bytes.size.toLong(), progress)
        assertEquals(setOf("model.bin"), target.parentFile!!.list()!!.toSet())
    }

    @Test fun mismatchedHashFailsAndLeavesNothing() = runBlocking {
        val target = File(tmp.newFolder("dl"), "model.bin")
        try {
            VerifiedDownloader().download(url(), "0".repeat(64), target)
            fail("expected ChecksumMismatchException")
        } catch (e: ChecksumMismatchException) {
            assertEquals(sha, e.actual)
        }
        assertFalse(target.exists())
        assertTrue(target.parentFile!!.list()!!.isEmpty())
    }

    @Test fun nullHashSkipsCheckAndReturnsComputedHash() = runBlocking {
        val target = File(tmp.newFolder("dl"), "model.bin")
        val actual = VerifiedDownloader().download(url(), null, target)
        assertEquals(sha, actual)
        assertArrayEquals(bytes, target.readBytes())
    }
}
