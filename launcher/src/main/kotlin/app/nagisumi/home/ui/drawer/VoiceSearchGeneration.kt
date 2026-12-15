// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

/** Main-thread generation gate for stale callbacks from a stopped or superseded search. */
internal class VoiceSearchGeneration {
    private var current = 0L

    fun start(): Long = ++current

    fun invalidate() {
        current++
    }

    fun accepts(token: Long): Boolean = token == current
}
