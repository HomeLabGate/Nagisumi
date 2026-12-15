// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import android.app.WallpaperManager
import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperApplierTest {
    @Test fun onlyChosenSurfacesAreUpdated() = runBlocking {
        val expectations = mapOf(
            WallpaperTarget.HOME to (3 to 2),
            WallpaperTarget.LOCK to (1 to 3),
            WallpaperTarget.BOTH to (3 to 3),
        )
        for ((choice, expected) in expectations) {
            var home = 1
            var lock = 2
            var calls = 0
            val result = WallpaperApplier().apply(choice, { byteArrayOf(3).inputStream() }) { stream, mask ->
                calls++
                val id = stream.read()
                if ((mask and WallpaperManager.FLAG_SYSTEM) != 0) home = id
                if ((mask and WallpaperManager.FLAG_LOCK) != 0) lock = id
                id
            }
            assertEquals(expected, home to lock)
            assertEquals(1, calls)
            assertEquals(ApplyResult.APPLIED, result)
        }
    }

    @Test fun streamIsOpenedWrittenAndClosedOffCallerThread() = runBlocking {
        val caller = Thread.currentThread()
        var openedOn: Thread? = null
        var writtenOn: Thread? = null
        var closedOn: Thread? = null
        val stream = object : ByteArrayInputStream(byteArrayOf(1)) {
            override fun close() {
                closedOn = Thread.currentThread()
                super.close()
            }
        }
        assertEquals(ApplyResult.APPLIED, WallpaperApplier().apply(
            WallpaperTarget.HOME,
            { openedOn = Thread.currentThread(); stream },
            { _, _ -> writtenOn = Thread.currentThread(); 1 },
        ))
        assertNotEquals(caller, openedOn)
        assertEquals(openedOn, writtenOn)
        assertEquals(openedOn, closedOn)
    }

    @Test fun zeroMissingStreamAndAccessFailureCanBeRetried() = runBlocking {
        val applier = WallpaperApplier()
        assertEquals(ApplyResult.FAILED, applier.apply(WallpaperTarget.LOCK, { null }) { _, _ ->
            error("Missing stream must not write")
        })
        assertEquals(ApplyResult.FAILED, applier.apply(WallpaperTarget.LOCK, { byteArrayOf().inputStream() }) { _, _ -> 0 })
        assertEquals(ApplyResult.FAILED, applier.apply(WallpaperTarget.LOCK, { throw IOException() }) { _, _ -> 1 })
        assertEquals(ApplyResult.FAILED, applier.apply(WallpaperTarget.LOCK, { byteArrayOf().inputStream() }) { _, _ ->
            throw SecurityException()
        })
        assertEquals(ApplyResult.APPLIED, applier.apply(WallpaperTarget.LOCK, { byteArrayOf().inputStream() }) { _, _ -> 1 })
    }

    @Test fun inFlightWriteRejectsAnotherRequest() = runBlocking {
        Executors.newSingleThreadExecutor().asCoroutineDispatcher().use { dispatcher ->
            val applier = WallpaperApplier(dispatcher)
            val started = CountDownLatch(1)
            val release = CountDownLatch(1)
            val first = async(start = CoroutineStart.UNDISPATCHED) {
                applier.apply(WallpaperTarget.HOME, { byteArrayOf().inputStream() }) { _, _ ->
                    started.countDown()
                    assertTrue(release.await(5, TimeUnit.SECONDS))
                    1
                }
            }
            try {
                assertTrue(started.await(5, TimeUnit.SECONDS))
                assertEquals(ApplyResult.BUSY, applier.apply(WallpaperTarget.LOCK, { byteArrayOf().inputStream() }) { _, _ ->
                    error("Second tap must not write")
                })
            } finally {
                release.countDown()
            }
            assertEquals(ApplyResult.APPLIED, first.await())
        }
    }
}
