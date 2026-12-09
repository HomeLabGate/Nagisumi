// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

/**
 * Dictation behaviour knobs (task 079a). The settings screen that edits
 * these is task 080; until then the defaults apply: tap-to-toggle,
 * auto-stop on silence, two-minute session limit.
 */
data class VoiceSettings(
    /** Hold the mic to talk, release to stop; a short tap still toggles. */
    val holdToTalk: Boolean = false,
    /** Stop after trailing silence once speech was heard. */
    val autoStopOnSilence: Boolean = true,
    /** Hard stop for one session, in seconds (SessionLimit clamps it). */
    val sessionLimitSeconds: Int = 120,
    /** Pause after a likely end of turn before auto-stopping, in ms. */
    val endOfTurnPauseMs: Long = 800L,
)
