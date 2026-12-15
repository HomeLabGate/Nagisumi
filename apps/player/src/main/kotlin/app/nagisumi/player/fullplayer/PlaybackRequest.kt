// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player.fullplayer

import java.net.URI

/** A bad selected item cannot be silently replaced by a different item. */
internal data class AcceptedPlaybackOrder(val indices: List<Int>, val selected: Int) {
    companion object {
        fun from(paths: List<String>, requested: Int): AcceptedPlaybackOrder? {
            val target = paths.getOrNull(requested) ?: return null
            if (!isPlayableReference(target)) return null
            val kept = paths.indices.filter { isPlayableReference(paths[it]) }
            return AcceptedPlaybackOrder(kept, kept.indexOf(requested))
        }
    }
}

internal fun isPlayableReference(raw: String): Boolean {
    if (raw.isBlank() || raw.any(Char::isISOControl)) return false
    if (raw.startsWith('/')) return true
    val uri = runCatching { URI(raw) }.getOrNull() ?: return false
    return when (uri.scheme?.lowercase()) {
        "file" -> uri.path?.startsWith('/') == true
        "content", "http", "https", "rfs" -> !uri.rawAuthority.isNullOrBlank()
        else -> false
    }
}

internal fun isLocalBookmarkReference(raw: String): Boolean {
    if (raw.isBlank() || raw.any(Char::isISOControl)) return false
    if (raw.startsWith('/')) return true
    val uri = runCatching { URI(raw) }.getOrNull() ?: return false
    return when (uri.scheme?.lowercase()) {
        "file" -> uri.path?.startsWith('/') == true
        "content" -> uri.authority == "com.android.externalstorage.documents"
        else -> false
    }
}

/** In-flight resolve and permission callbacks must belong to the current request. */
internal class PlaybackRevision {
    var current: Long = 0L
        private set
    fun advance(): Long = ++current
    fun isCurrent(token: Long): Boolean = current == token
}
