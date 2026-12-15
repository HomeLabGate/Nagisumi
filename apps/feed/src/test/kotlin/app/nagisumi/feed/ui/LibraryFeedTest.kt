// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import app.nagisumi.core.media.core.FeedPos
import app.nagisumi.core.media.data.db.MediaEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFeedTest {
    @Test
    fun historyRestoresTheLastSwipedItemAfterWatchingReordersIt() {
        val original = listOf(30L, 20L, 60L, 10L)
        assertEquals(1, FeedPos.startIndex(original, startId = 20, saved = null))

        val saved = FeedPos.decode(FeedPos(0, 60, 2).encode())
        val reordered = listOf(60L, 30L, 20L, 10L)
        assertEquals(0, FeedPos.startIndex(reordered, startId = 20, saved = saved))
        assertEquals(
            2,
            FeedPos.startIndex(listOf(30, 20, 10), startId = 20, saved = saved),
        )
    }

    @Test
    fun libraryFeedsDoNotOverwriteTheRandomOrSavedPosition() {
        assertEquals("random", FeedSpec.Random(1).positionKey)
        assertEquals(FeedSpec.Random(1).positionKey, FeedSpec.Random(2).positionKey)
        assertEquals("saved_new_3:Clips", FeedSpec.Saved(true, "3:Clips").positionKey)
        assertNull(FeedSpec.Liked.positionKey)
        assertNull(FeedSpec.History.positionKey)
        assertNull(FeedSpec.Playlist(9).positionKey)
        assertNull(FeedSpec.Search("dogs", listOf(4)).positionKey)
    }

    @Test
    fun selectedTagsAndTextNarrowTheSameResultsInLibraryAndViewer() {
        assertTrue(matchesTaggedQuery("Clip", "Orange dog", " DOG ", hasTags = true))
        assertTrue(matchesTaggedQuery("Dog walk", "", "dog", hasTags = true))
        assertTrue(matchesTaggedQuery("Clip", "", " ", hasTags = true))
        assertFalse(matchesTaggedQuery("Clip", "Orange cat", "dogs", hasTags = true))
        // A text-only search is already filtered in Room, which also searches folder and tag names.
        assertTrue(matchesTaggedQuery("Clip", "", "animals", hasTags = false))
    }
    @Test fun unwatchedUsesActualHistoryForVideosOnly() {
        val video = MediaEntity(id = 1L, sourceId = 1L, uri = "fixture:1", name = "Synthetic",
            relativePath = "", mime = "video/mp4", kind = "video", size = 1L,
            dateModified = 0L, dateAdded = 0L)
        val finished = video.copy(id = 2L, lastWatchedAt = 7L)
        val skipped = video.copy(id = 3L, lastPositionMs = 580L)
        val cleared = video.copy(id = 4L, watchCount = 5)
        val photo = video.copy(id = 5L, kind = "image")
        assertEquals(listOf(1L, 3L, 4L),
            listOf(video, finished, skipped, cleared, photo).unwatchedClips().map { it.id })
    }
}
