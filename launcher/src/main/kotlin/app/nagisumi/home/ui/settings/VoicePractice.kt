// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.ime.DictationSession
import app.nagisumi.voice.ime.DictationSink
import app.nagisumi.voice.ime.VoiceSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class PracticeState(
    val phase: DictationSession.State = DictationSession.State.Idle,
    val text: String = "",
    val error: Boolean = false,
)

/** One screen owns the microphone, the native engine, and the unsaved transcript. */
internal class VoicePractice(private val scope: CoroutineScope) {
    private val current = MutableStateFlow(PracticeState())
    val state = current.asStateFlow()

    private var session: DictationSession? = null
    private var engine: SpeechEngine? = null
    private var observer: Job? = null

    fun start(engineProvider: () -> SpeechEngine, frames: () -> Flow<ShortArray>) {
        if (session != null) return
        current.value = PracticeState(phase = DictationSession.State.Listening)
        val instance = engineProvider()
        engine = instance
        var committed = ""
        val sink = object : DictationSink {
            override fun textBeforeCursor(): String = committed

            private fun show(partial: String = "") {
                current.update { it.copy(text = (committed.trimEnd() + " " + partial).trim()) }
            }

            override fun setComposing(text: String) = show(text)

            override fun commit(text: String) {
                committed += text
                show()
            }

            override fun clearComposing() = show()
        }
        val recording = DictationSession(
            scope = scope,
            engine = instance,
            frames = frames,
            sink = sink,
            settings = { VoiceSettings() },
        )
        session = recording
        recording.start()
        observer = scope.launch {
            recording.state.first { phase ->
                current.update { it.copy(phase = phase) }
                phase == DictationSession.State.Idle
            }
            if (session === recording) {
                current.update { it.copy(error = recording.error.value != null) }
                session = null
                engine = null
                instance.release()
            }
        }
    }

    fun stop() {
        session?.stop()
    }

    fun clear() {
        observer?.cancel()
        observer = null
        session?.cancel()
        session = null
        engine?.release()
        engine = null
        current.value = PracticeState()
    }
}
