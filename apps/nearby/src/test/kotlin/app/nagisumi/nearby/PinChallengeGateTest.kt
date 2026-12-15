// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.nearby

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PinChallengeGateTest {
    @Test fun observingAgainRetainsOnlyTheOperationUntilConsumed() {
        val gate = PinChallengeGate<String>()
        val request = gate.offer("Synthetic peer", "generated-transfer")
        assertEquals(request, gate.current.value)
        assertEquals("generated-transfer", gate.take(request.token)?.operation)
        assertNull(gate.current.value)
        assertNull(gate.take(request.token))
    }

    @Test fun anOldTimeoutCannotClearANewerChallenge() {
        val gate = PinChallengeGate<String>()
        val old = gate.offer("Synthetic peer", "old")
        assertEquals(old, gate.take(old.token))
        val next = gate.offer("Synthetic peer", "next")
        assertNull(gate.take(old.token))
        assertEquals(next, gate.current.value)
        assertEquals(next, gate.take(next.token))
        assertNull(gate.current.value)
    }

    @Test fun retryAndCancelCanOnlyClaimTheSameChallengeOnce() {
        val gate = PinChallengeGate<Int>()
        val token = gate.offer("Synthetic peer", 1).token
        val pool = Executors.newFixedThreadPool(2)
        try {
            val claims = List(2) { pool.submit<Boolean> { gate.take(token) != null } }
            assertEquals(1, claims.count { it.get(3, TimeUnit.SECONDS) })
        } finally {
            pool.shutdownNow()
        }
    }

    @Test fun retryCannotFollowADifferentOrMissingEndpoint() {
        val peer = Peer(DeviceInfo(alias = "Synthetic", fingerprint = "generated-peer"), "192.0.2.10")
        assertTrue(peer.sameSendEndpoint(peer.copy(lastSeen = 4L)))
        assertTrue(emptyList<Peer>().none(peer::sameSendEndpoint))
        assertFalse(peer.sameSendEndpoint(peer.copy(address = "192.0.2.11")))
        assertFalse(peer.sameSendEndpoint(peer.copy(info = peer.info.copy(fingerprint = "other"))))
        assertFalse(peer.sameSendEndpoint(peer.copy(info = peer.info.copy(protocol = "http"))))
        assertFalse(peer.sameSendEndpoint(peer.copy(info = peer.info.copy(port = 9090))))
    }
}
