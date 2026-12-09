// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import app.nagisumi.voice.asr.AsrEvent
import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.core.DictationPipeline
import app.nagisumi.voice.core.PipelineConfig
import app.nagisumi.voice.core.PipelineResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch

/** Where dictated text goes; the IME service implements this over InputConnection. */
interface DictationSink {
    /** Text already in the field before the cursor, for smart spacing. */
    fun textBeforeCursor(): String?

    /** Show [text] as the composing (not yet final) region. */
    fun setComposing(text: String)

    /** Commit final [text], replacing any composing region. */
    fun commit(text: String)

    /** Drop the composing region without committing it. */
    fun clearComposing()
}

/**
 * One tap-to-toggle dictation session: Idle -> Listening -> Finishing -> Idle.
 *
 * Pure apart from the injected [engine], [frames] source and [sink], so unit
 * tests drive it with a fake engine. [stop] ends the frame flow, which is
 * what makes the engine finish and emit [AsrEvent.Final]; the recorder job
 * behind [frames] is cancelled at the same time so the mic closes at once.
 */
class DictationSession(
    private val scope: CoroutineScope,
    private val engine: SpeechEngine,
    private val frames: () -> Flow<ShortArray>,
    private val sink: DictationSink,
    private val pipeline: DictationPipeline = DictationPipeline(),
    private val config: () -> PipelineConfig = { PipelineConfig() },
) {
    enum class State { Idle, Listening, Finishing }

    private val _state = MutableStateFlow(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    /** Committed words plus the live partial, for the panel's transcript line. */
    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var job: Job? = null
    private var frameJob: Job? = null
    private var input: Channel<ShortArray>? = null
    private val committedRaw = ArrayList<String>()
    private var partial = ""

    fun toggle() {
        when (_state.value) {
            State.Idle -> start()
            State.Listening -> stop()
            State.Finishing -> Unit
        }
    }

    fun start() {
        if (_state.value != State.Idle) return
        committedRaw.clear()
        partial = ""
        _transcript.value = ""
        _error.value = null
        _state.value = State.Listening
        val channel = Channel<ShortArray>(Channel.UNLIMITED)
        input = channel
        frameJob = scope.launch {
            try {
                frames().collect { channel.trySend(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: "Microphone error"
            } finally {
                channel.close()
            }
        }
        job = scope.launch {
            try {
                engine.transcribe(channel.consumeAsFlow()).collect { onEvent(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e.message ?: "Dictation failed")
            } finally {
                if (_state.value != State.Idle) finishToIdle()
            }
        }
    }

    /** Stop listening; the engine finishes and its Final event ends the session. */
    fun stop() {
        if (_state.value != State.Listening) return
        _state.value = State.Finishing
        frameJob?.cancel()
        frameJob = null
        input?.close()
    }

    /** Abandon the session at once (input view finished, service destroyed). */
    fun cancel() {
        frameJob?.cancel()
        frameJob = null
        job?.cancel()
        job = null
        input?.close()
        input = null
        if (_state.value != State.Idle) {
            sink.clearComposing()
            finishToIdle()
        }
    }

    private fun onEvent(event: AsrEvent) {
        when (event) {
            is AsrEvent.Partial -> {
                if (_state.value == State.Listening && event.text.isNotBlank()) {
                    partial = event.text.trim()
                    sink.setComposing(partial)
                    publishTranscript()
                }
            }
            is AsrEvent.Commit -> commitChunk(event.text)
            is AsrEvent.Final -> {
                commitRemainder(event.text)
                sink.clearComposing()
                finishToIdle()
            }
            is AsrEvent.Error -> fail(event.message)
            is AsrEvent.EndOfTurn -> Unit
        }
    }

    private fun commitChunk(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        committedRaw.add(text)
        partial = ""
        commitProcessed(text)
        publishTranscript()
    }

    /** Final carries the whole session text; commit only what Commit missed. */
    private fun commitRemainder(finalText: String) {
        val final = finalText.trim()
        if (final.isEmpty()) return
        val committed = committedRaw.joinToString(" ")
        val remainder = when {
            committed.isEmpty() -> final
            final == committed -> ""
            final.startsWith("$committed ") -> final.removePrefix(committed).trim()
            else -> ""
        }
        if (remainder.isNotEmpty()) {
            committedRaw.add(remainder)
            commitProcessed(remainder)
        }
        partial = ""
        publishTranscript()
    }

    private fun commitProcessed(raw: String) {
        val processed = when (val result = pipeline.process(raw, config())) {
            is PipelineResult.Success -> result.finalText
            is PipelineResult.NoSpeech -> ""
            is PipelineResult.Error -> raw
        }
        val spaced = TextInsertion.withSmartSpacing(sink.textBeforeCursor(), processed)
        if (spaced.isNotEmpty()) sink.commit(spaced)
    }

    private fun fail(message: String) {
        _error.value = message
        sink.clearComposing()
        frameJob?.cancel()
        frameJob = null
        input?.close()
        finishToIdle()
    }

    private fun finishToIdle() {
        _state.value = State.Idle
        job = null
        input = null
    }

    private fun publishTranscript() {
        val committed = committedRaw.joinToString(" ")
        _transcript.value = listOf(committed, partial)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
    }
}
