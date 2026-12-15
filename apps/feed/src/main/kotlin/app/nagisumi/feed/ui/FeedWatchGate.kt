// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

/** Main-thread evidence for one feed player. Each load has its own callback identity. */
internal class FeedWatchGate {
    data class Load(val itemId: Long, val mediaId: String)
    private var next = 0L
    private var selected: Long? = null
    private var frameSeen = false
    private var failed = false
    private var recorded = false
    var load: Load? = null
        private set

    fun select(itemId: Long?) {
        if (selected != itemId) recorded = false
        selected = itemId
        load = null
        frameSeen = false
        failed = false
    }

    fun begin(itemId: Long): Load {
        select(itemId)
        return Load(itemId, "feed:$itemId:${++next}").also { load = it }
    }

    fun rendered(mediaId: String?): Boolean {
        if (mediaId == null || load?.mediaId != mediaId || failed) return false
        frameSeen = true
        return true
    }

    fun failed(mediaId: String?): Boolean {
        if (mediaId == null || load?.mediaId != mediaId) return false
        failed = true
        return true
    }

    fun record(mediaId: String?, visibleItem: Long?, playing: Boolean, foreground: Boolean): Long? {
        val current = load ?: return null
        if (current.mediaId != mediaId || current.itemId != visibleItem || !playing ||
            !foreground || !frameSeen || failed || recorded
        ) return null
        recorded = true
        return current.itemId
    }
}
