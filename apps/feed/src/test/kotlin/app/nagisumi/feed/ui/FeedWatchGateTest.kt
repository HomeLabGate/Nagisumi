// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class FeedWatchGateTest {
    @Test fun prepareAndAFailedDecodeDoNotEnterHistory() {
        val gate = FeedWatchGate()
        val attempt = gate.begin(8).mediaId
        assertNull(gate.record(attempt, 8, playing = true, foreground = true))
        gate.failed(attempt)
        assertFalse(gate.rendered(attempt))
        assertNull(gate.record(attempt, 8, playing = true, foreground = true))
    }

    @Test fun oldCallbackCannotMarkNewPageOrSameItemRetry() {
        val gate = FeedWatchGate()
        val old = gate.begin(8).mediaId
        val next = gate.begin(9).mediaId
        assertFalse(gate.rendered(old))
        assertNull(gate.record(next, 9, playing = true, foreground = true))
        val retry = gate.begin(9).mediaId
        assertFalse(gate.rendered(next))
        gate.rendered(retry)
        assertEquals(9L, gate.record(retry, 9, playing = true, foreground = true))
    }

    @Test fun pausedOrBackgroundFrameCountsOnlyOnceAfterResume() {
        val gate = FeedWatchGate()
        val attempt = gate.begin(8).mediaId
        gate.rendered(attempt)
        assertNull(gate.record(attempt, 8, playing = false, foreground = true))
        assertNull(gate.record(attempt, 8, playing = true, foreground = false))
        assertNull(gate.record(attempt, null, playing = true, foreground = true))
        assertEquals(8L, gate.record(attempt, 8, playing = true, foreground = true))
        assertNull(gate.record(attempt, 8, playing = true, foreground = true))
        val retry = gate.begin(8).mediaId
        gate.rendered(retry)
        assertNull(gate.record(retry, 8, playing = true, foreground = true))
    }
}
