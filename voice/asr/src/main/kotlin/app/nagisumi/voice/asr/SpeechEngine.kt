// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import app.nagisumi.core.common.Outcome
import kotlinx.coroutines.flow.Flow

/**
 * A speech-to-text engine, shaped for tinyasr's live session events
 * (commit, partial, end-of-utterance) so the on-device engine and the
 * optional server engine share one interface.
 */
interface SpeechEngine {
    val id: String

    /** Loads whatever the engine needs before [transcribe] can run. */
    suspend fun prepare(): Outcome<Unit>

    /** Consumes 16 kHz mono PCM16 frames until the flow completes (that is 'stop'). */
    fun transcribe(frames: Flow<ShortArray>): Flow<AsrEvent>

    fun release()
}

sealed interface AsrEvent {
    /** Final words, to append. */
    data class Commit(val text: String) : AsrEvent

    /** Open words; replaces the previous [Partial]. */
    data class Partial(val text: String) : AsrEvent

    data class EndOfTurn(val probability: Float) : AsrEvent

    /** Whole session text, once, after the frame flow completes. */
    data class Final(val text: String) : AsrEvent

    data class Error(val message: String) : AsrEvent
}
