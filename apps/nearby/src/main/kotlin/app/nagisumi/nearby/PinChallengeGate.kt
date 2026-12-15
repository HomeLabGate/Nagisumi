// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.nearby

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** No PIN is part of this state. A challenge token is consumed at most once. */
internal class PinChallengeGate<T> {
    data class Challenge<T>(val token: Long, val label: String, val operation: T)
    private val active = MutableStateFlow<Challenge<T>?>(null)
    val current = active.asStateFlow()
    private var next = 0L

    @Synchronized
    fun offer(label: String, operation: T): Challenge<T> {
        val challenge = Challenge(++next, label, operation)
        active.value = challenge
        return challenge
    }

    @Synchronized
    fun take(token: Long): Challenge<T>? {
        val challenge = active.value?.takeIf { it.token == token } ?: return null
        active.value = null
        return challenge
    }
}

internal fun Peer.sameSendEndpoint(other: Peer): Boolean =
    info.fingerprint == other.info.fingerprint && address == other.address &&
        info.port == other.info.port && info.protocol == other.info.protocol
