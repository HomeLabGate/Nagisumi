// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player.fullplayer

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoBookmarkTest {
    @Test fun aFilenameAloneCannotBindBookmarks() = runBlocking {
        val a = "file:///sample/a/clip.mp4"
        val b = "file:///sample/b/clip.mp4"
        val bytes = ByteArray(100) { it.toByte() }
        val key = bookmarkKey(a, bytes.inputStream())
        assertEquals(key, bookmarkKey(a, bytes.inputStream()))
        assertNotEquals(key, bookmarkKey(b, bytes.inputStream()))
        assertNotEquals(key, bookmarkKey(a, bytes.copyOf(30).inputStream()))
        bytes[74] = 0
        assertNotEquals(key, bookmarkKey(a, bytes.inputStream()))
    }

    @Test fun marksNeverClampIntoShorterReplacement() {
        val mark = VideoBookmark("sample", "First take", 2100)
        assertEquals(2100L, bookmarkSeekPosition(mark, 3000))
        assertNull(bookmarkSeekPosition(mark, 2100))
        assertNull(bookmarkSeekPosition(mark, 1500))
        assertNull(bookmarkSeekPosition(mark.copy(atMs = -1), 3000))
    }

    @Test fun remoteAndTemporaryProvidersCannotSupplyBookmarkOrigins() {
        assertTrue(isLocalBookmarkReference("file:///sample/clip.mp4"))
        assertTrue(isLocalBookmarkReference("/sample/clip.mp4"))
        assertTrue(isLocalBookmarkReference("content://com.android.externalstorage.documents/document/example"))
        assertFalse(isLocalBookmarkReference("https://example.invalid/sample.mp4"))
        assertFalse(isLocalBookmarkReference("rfs://example/sample.mp4"))
        assertFalse(isLocalBookmarkReference("content://example.fileprovider/cache/clip.mp4"))
    }
}
