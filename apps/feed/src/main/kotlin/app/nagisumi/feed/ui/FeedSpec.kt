// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import app.nagisumi.core.media.core.FolderFilter
import app.nagisumi.core.media.data.db.MediaEntity
import app.nagisumi.core.media.data.db.MediaKind
import app.nagisumi.core.media.data.repo.LibraryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** What a feed shows. Saved folders include their descendants. */
internal sealed interface FeedSpec {
    data class Random(val seed: Long) : FeedSpec
    data class Saved(
        val newestFirst: Boolean, val folder: String = "", val unwatched: Boolean = false,
    ) : FeedSpec
    data class Pictures(val newestFirst: Boolean) : FeedSpec
    data object Liked : FeedSpec
    data object History : FeedSpec
    data object Hidden : FeedSpec
    data object WatchLater : FeedSpec
    data class Playlist(val id: Long, val unwatched: Boolean = false) : FeedSpec
    data class Search(val query: String, val tagIds: List<Long>) : FeedSpec

    fun items(repo: LibraryRepository, showHidden: Boolean = false): Flow<List<MediaEntity>> =
        when (this) {
            is Random -> repo.videos(showHidden)
            is Saved -> {
                val filter = FolderFilter.decode(folder)
                val videos = repo.videosByDate(newestFirst, showHidden)
                if (filter == null) videos else videos.map { items ->
                    items.filter { filter.matches(it.sourceId, it.relativePath) }
                }
            }
            is Pictures -> repo.images(newestFirst, showHidden)
            Liked -> repo.liked(showHidden)
            History -> repo.history(showHidden)
            WatchLater -> flowOf(emptyList()) // Resolved with app-local saved IDs by FeedModel.
            Hidden -> if (showHidden) repo.hidden() else flowOf(emptyList())
            is Playlist -> repo.playlistItems(id, showHidden)
            is Search -> repo.search(query, tagIds, showHidden).map { results ->
                results.filter {
                    it.kind != MediaKind.AUDIO.id &&
                        matchesTaggedQuery(it.name, it.note, query, tagIds.isNotEmpty())
                }
            }
        }

    val onlyUnwatched: Boolean
        get() = when (this) {
            is Saved -> unwatched
            is Playlist -> unwatched
            else -> false
        }

    val positionKey: String?
        get() = when (this) {
            is Random -> "random"
            is Saved -> "saved_${if (newestFirst) "new" else "old"}_$folder"
            else -> null
        }
}

// The repository's all-tags query returns the intersection of tag IDs. Apply text there too.
internal fun matchesTaggedQuery(
    name: String,
    note: String,
    query: String,
    hasTags: Boolean,
): Boolean {
    val text = query.trim()
    return !hasTags || text.isEmpty() ||
        name.contains(text, ignoreCase = true) || note.contains(text, ignoreCase = true)
}

internal fun List<MediaEntity>.unwatchedClips() = filter {
    it.kind == MediaKind.VIDEO.id && it.lastWatchedAt == 0L
}
