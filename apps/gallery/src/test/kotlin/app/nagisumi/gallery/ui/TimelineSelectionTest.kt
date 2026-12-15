// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import app.nagisumi.core.media.data.db.MediaEntity
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineSelectionTest {
    private val startingDay = Instant.parse("2026-01-01T12:00:00Z").toEpochMilli()
    private val items = (1L..500L).map { id ->
        val video = id % 5L == 0L
        MediaEntity(
            id = id,
            sourceId = if (id <= 250) 1 else 2,
            uri = "content://test.example/media/$id",
            name = "Fixture $id",
            relativePath = if (id <= 250) "Album A" else "Album B",
            mime = if (video) "video/mp4" else "image/png",
            kind = if (video) "video" else "image",
            size = 40,
            dateModified = startingDay + (id % 3) * 86_400_000,
            dateAdded = startingDay,
        )
    }

    @Test
    fun `500 photos and videos form two albums and three dates`() {
        assertEquals(2, items.groupBy(MediaEntity::galleryAlbum).size)
        val days = timelineDays(items.sortedByDescending(MediaEntity::dateModified), ZoneOffset.UTC)
        assertEquals(3, days.size)
        assertEquals(500, days.values.sumOf { it.size })
        assertEquals(100, days.values.flatten().count { it.kind == "video" })
    }

    @Test
    fun `range follows visible order and album changes do not substitute an anchor`() {
        val chosen = TimelineSelection().toggle(items[0])
        val ranged = chosen.range(items, items[4])
        assertEquals(setOf(1L, 2L, 3L, 4L, 5L), ranged.chosen.keys)
        val reversed = ranged.range(items.reversed(), items[7])
        assertEquals((1L..8L).toSet(), reversed.chosen.keys)
        val otherAlbum = reversed.range(items.drop(250), items[252])
        assertEquals((1L..8L).toSet() + 253L, otherAlbum.chosen.keys)
    }

    @Test
    fun `revoke and changed URI require review and never substitute neighbors`() {
        val chosen = TimelineSelection().toggle(items[0]).toggle(items[1]).toggle(items[4])
        val changed = items[4].copy(uri = "content://test.example/media/other")
        val fresh = (items - items[4] + changed).reversed()
        val review = reviewTimelineShare(chosen, fresh) { it.id != 2L }
        assertEquals(listOf(1L), review.available.map { it.id })
        assertEquals(listOf(2L, 5L), review.missing.map { it.id })
        assertEquals(setOf(1L, 2L, 5L), chosen.chosen.keys)
        val confirmed = chosen.remove(review.missing.map { it.id }.toSet())
        val retried = reviewTimelineShare(confirmed, fresh) { true }
        assertEquals(listOf(1L), retried.available.map { it.id })
        assertTrue(retried.missing.isEmpty())
    }
}
