// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import app.nagisumi.core.media.data.db.MediaEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class GalleryAlbum(val sourceId: Long, val path: String)

internal fun MediaEntity.galleryAlbum() = GalleryAlbum(sourceId, relativePath)

internal fun timelineDays(
    entries: List<MediaEntity>,
    zone: ZoneId,
): Map<LocalDate?, List<MediaEntity>> = entries.groupBy {
    val time = it.dateModified.takeIf { value -> value > 0L } ?: it.dateAdded
    if (time > 0L) Instant.ofEpochMilli(time).atZone(zone).toLocalDate() else null
}

/** IDs, not positions, cross the viewer and album/sort boundaries. */
internal data class TimelineSelection(
    val chosen: Map<Long, MediaEntity> = emptyMap(),
    val anchor: Long? = null,
) {
    fun toggle(item: MediaEntity): TimelineSelection = if (item.id in chosen) {
        val remaining = chosen - item.id
        TimelineSelection(remaining, remaining.keys.lastOrNull())
    } else TimelineSelection(chosen + (item.id to item), item.id)

    fun range(ordered: List<MediaEntity>, end: MediaEntity): TimelineSelection {
        val from = ordered.indexOfFirst { it.id == anchor }
        val to = ordered.indexOfFirst { it.id == end.id }
        // A hidden, filtered or revoked anchor must not become a different item.
        if (to < 0) return this
        if (from < 0) return TimelineSelection(chosen + (end.id to end), end.id)
        val additions = ordered.subList(minOf(from, to), maxOf(from, to) + 1)
        return TimelineSelection(chosen + additions.associateBy { it.id }, end.id)
    }

    fun remove(ids: Set<Long>): TimelineSelection =
        TimelineSelection(chosen - ids, anchor?.takeUnless { it in ids })
}

internal data class TimelineShareReview(
    val available: List<MediaEntity>,
    val missing: List<MediaEntity>,
)

internal fun reviewTimelineShare(
    chosen: TimelineSelection,
    current: List<MediaEntity>,
    readable: (MediaEntity) -> Boolean,
): TimelineShareReview {
    val byId = current.associateBy { it.id }
    val available = mutableListOf<MediaEntity>()
    val missing = mutableListOf<MediaEntity>()
    for ((id, original) in chosen.chosen) {
        val latest = byId[id]
        if (latest != null && latest.uri == original.uri && readable(latest)) available += latest
        else missing += original
    }
    return TimelineShareReview(available, missing)
}
