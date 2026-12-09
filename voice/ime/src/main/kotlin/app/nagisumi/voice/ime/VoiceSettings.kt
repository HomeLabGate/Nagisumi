// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import app.nagisumi.voice.asr.ServerProfile
import app.nagisumi.voice.core.Snippet
import app.nagisumi.voice.models.ModelPacks

/**
 * Dictation behaviour knobs, edited in Settings → Voice (task 080) and
 * persisted by [VoiceSettingsStore]. Defaults: tap-to-toggle, auto-stop on
 * silence, two-minute session limit, provisional English pack, local
 * history off.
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
    /** tinyasr pack dictation runs on; provisional default until task 083. */
    val packId: String = ModelPacks.DEFAULT_ENGLISH_PACK,
    /** Cleanup rule toggles (apply when a cleanup engine is in use). */
    val cleanupSelfCorrection: Boolean = true,
    val cleanupSpokenPunctuation: Boolean = true,
    val cleanupNumberedLists: Boolean = true,
    /** Custom dictionary terms, exact spellings preferred. */
    val dictionaryTerms: List<String> = emptyList(),
    /** Spoken trigger phrases expanded in the final text. */
    val snippets: List<Snippet> = emptyList(),
    /** Keep dictated text on this phone. Off by default. */
    val localHistory: Boolean = false,
    /** Where dictation runs: on this phone (default) or the user's server. */
    val engine: VoiceEngine = VoiceEngine.ON_DEVICE,
    /** Non-secret server profile; secrets live in the Keystore credential store. */
    val serverProfile: ServerProfile = ServerProfile(name = "Your server"),
)

/** Dictation engine choice, Settings → Voice → Engine (task 082). */
enum class VoiceEngine {
    ON_DEVICE,
    SERVER,
}
