// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player

import app.nagisumi.player.fullplayer.AcceptedPlaybackOrder
import app.nagisumi.player.fullplayer.PlaybackRevision
import app.nagisumi.player.fullplayer.isPlayableReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRequestTest {
    @Test fun invalidSelectionNeverFallsBackToAnotherValidItem() {
        val queue = listOf("file:///fixture/a.mp4", "invalid://host/missing", "content://fixture/videos/c")
        assertNull(AcceptedPlaybackOrder.from(queue, 1))
        assertNull(AcceptedPlaybackOrder.from(queue, 3))
        assertNull(AcceptedPlaybackOrder.from(emptyList(), 0))
        assertEquals(AcceptedPlaybackOrder(listOf(0, 2), 1), AcceptedPlaybackOrder.from(queue, 2))
    }

    @Test fun unsupportedAndAuthoritylessReferencesAreRejected() {
        assertFalse(isPlayableReference("content:///empty"))
        assertFalse(isPlayableReference("https:///missing"))
        assertFalse(isPlayableReference("file:relative.mp4"))
        assertTrue(isPlayableReference("/fixture/real file.mp4"))
        assertTrue(isPlayableReference("rfs://fixture/folder/generated.mp4"))
    }

    @Test fun staleGrantOrResolutionCannotReplaceTheNewRequest() {
        val revision = PlaybackRevision()
        val a = revision.advance()
        val b = revision.advance()
        val c = revision.advance()
        assertFalse(revision.isCurrent(a))
        assertFalse(revision.isCurrent(b))
        assertTrue(revision.isCurrent(c))
    }
}
