// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import app.nagisumi.voice.asr.AsrEvent
import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.audio.EnergyVad
import app.nagisumi.voice.audio.SessionLimit
import app.nagisumi.voice.core.DictationPipeline
import app.nagisumi.voice.core.PipelineConfig
import app.nagisumi.voice.core.PipelineResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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
 *
 * Auto-stop (task 079a): trailing silence after speech, a likely
 * [AsrEvent.EndOfTurn] followed by a pause, and the [SessionLimit] length
 * all end the session the same way [stop] does.
 *
 * Command mode (task 088): when [start] gets a non-empty selection, the
 * transcript is an instruction for rewriting that selection, not text to
 * insert. Nothing is composed or committed into the field (either would
 * destroy the selection); on Final, [onCommand] receives the selection
 * and the spoken instruction.
 */
class DictationSession(
    private val scope: CoroutineScope,
    private val engine: SpeechEngine,
    private val frames: () -> Flow<ShortArray>,
    private val sink: DictationSink,
    private val pipeline: DictationPipeline = DictationPipeline(),
    private val config: () -> PipelineConfig = { PipelineConfig() },
    private val settings: () -> VoiceSettings = { VoiceSettings() },
    private val onCommand: (selection: String, instruction: String) -> Unit = { _, _ -> },
) {
    enum class State { Idle, Listening, Finishing }

    private val _state = MutableStateFlow(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    /** Committed words plus the live partial, for the panel's transcript line. */
    private val _transcript = MutableStateFlow("")
    val transcript: StateFlow<String> = _transcript.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /**
     * Exact text the last finished session inserted (smart-spacing prefix
     * included), for the rewrite chips (task 087). Empty while listening
     * and after a cancelled or failed session.
     */
    private val _lastCommitted = MutableStateFlow("")
    val lastCommitted: StateFlow<String> = _lastCommitted.asStateFlow()

    /** True while a command-mode session edits the selection (task 088). */
    private val _editingSelection = MutableStateFlow(false)
    val editingSelection: StateFlow<Boolean> = _editingSelection.asStateFlow()

    private var commandSelection: String? = null

    private var job: Job? = null
    private var frameJob: Job? = null
    private var limitJob: Job? = null
    private var endOfTurnJob: Job? = null
    private var input: Channel<ShortArray>? = null
    private val committedRaw = ArrayList<String>()
    private var partial = ""
    private val inserted = StringBuilder()

    fun toggle(selection: String? = null) {
        when (_state.value) {
            State.Idle -> start(selection)
            State.Listening -> stop()
            State.Finishing -> Unit
        }
    }

    /** [selection] non-empty starts command mode over that text (task 088). */
    fun start(selection: String? = null) {
        if (_state.value != State.Idle) return
        commandSelection = selection?.takeIf { it.isNotEmpty() }
        _editingSelection.value = commandSelection != null
        committedRaw.clear()
        partial = ""
        inserted.clear()
        _lastCommitted.value = ""
        _transcript.value = ""
        _error.value = null
        _state.value = State.Listening
        val channel = Channel<ShortArray>(Channel.UNLIMITED)
        input = channel
        val current = settings()
        val silence = if (current.autoStopOnSilence) {
            EnergyVad.AutoStopDetector()
        } else {
            null
        }
        limitJob = scope.launch {
            delay(SessionLimit.sanitize(current.sessionLimitSeconds) * 1_000L)
            stop()
        }
        frameJob = scope.launch {
            try {
                frames().collect { frame ->
                    channel.trySend(frame)
                    if (silence != null && silence.processChunk(frame)) stop()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (input === channel) _error.value = e.message ?: "Microphone error"
            } finally {
                channel.close()
            }
        }
        job = scope.launch {
            try {
                engine.transcribe(channel.consumeAsFlow()).collect {
                    if (input === channel) onEvent(it)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (input === channel) fail(e.message ?: "Dictation failed")
            } finally {
                // A cancelled collector can unwind after the next recording starts.
                if (input === channel) finishToIdle()
            }
        }
    }

    /** Stop listening; the engine finishes and its Final event ends the session. */
    fun stop() {
        if (_state.value != State.Listening) return
        _state.value = State.Finishing
        cancelTimers()
        frameJob?.cancel()
        frameJob = null
        input?.close()
    }

    /** Abandon the session at once (input view finished, service destroyed). */
    fun cancel() {
        cancelTimers()
        frameJob?.cancel()
        frameJob = null
        job?.cancel()
        job = null
        input?.close()
        input = null
        if (_state.value != State.Idle) {
            if (commandSelection == null) sink.clearComposing()
            inserted.clear()
            _lastCommitted.value = ""
            finishToIdle()
        }
    }

    private fun onEvent(event: AsrEvent) {
        when (event) {
            is AsrEvent.Partial -> {
                if (_state.value == State.Listening && event.text.isNotBlank()) {
                    endOfTurnJob?.cancel()
                    endOfTurnJob = null
                    partial = event.text.trim()
                    if (commandSelection == null) sink.setComposing(partial)
                    publishTranscript()
                }
            }
            is AsrEvent.Commit -> commitChunk(event.text)
            is AsrEvent.Final -> {
                commitRemainder(event.text)
                val selection = commandSelection
                if (selection == null) {
                    sink.clearComposing()
                    finishToIdle()
                } else {
                    val instruction = committedRaw.joinToString(" ").trim()
                    finishToIdle()
                    onCommand(selection, instruction)
                }
            }
            is AsrEvent.Error -> fail(event.message)
            is AsrEvent.EndOfTurn -> {
                if (_state.value == State.Listening && event.probability > 0.5f) {
                    endOfTurnJob?.cancel()
                    endOfTurnJob = scope.launch {
                        delay(settings().endOfTurnPauseMs)
                        stop()
                    }
                }
            }
        }
    }

    private fun cancelTimers() {
        limitJob?.cancel()
        limitJob = null
        endOfTurnJob?.cancel()
        endOfTurnJob = null
    }

    private fun commitChunk(raw: String) {
        endOfTurnJob?.cancel()
        endOfTurnJob = null
        val text = raw.trim()
        if (text.isEmpty()) return
        committedRaw.add(text)
        partial = ""
        if (commandSelection == null) commitProcessed(text)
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
            if (commandSelection == null) commitProcessed(remainder)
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
        if (spaced.isNotEmpty()) {
            sink.commit(spaced)
            inserted.append(spaced)
        }
    }

    private fun fail(message: String) {
        cancelTimers()
        _error.value = message
        if (commandSelection == null) sink.clearComposing()
        frameJob?.cancel()
        frameJob = null
        input?.close()
        finishToIdle()
    }

    /** The chips replaced the dictated span; track the replacement instead. */
    fun replaceLastCommitted(text: String) {
        _lastCommitted.value = text
    }

    /** Drop the rewrite target (input view finished, field changed). */
    fun clearLastCommitted() {
        _lastCommitted.value = ""
        _transcript.value = ""
        _error.value = null
        inserted.clear()
        committedRaw.clear()
        partial = ""
    }

    private fun finishToIdle() {
        // Engines can finish before the user releases the mic.
        frameJob?.cancel()
        frameJob = null
        input?.close()
        cancelTimers()
        commandSelection = null
        _editingSelection.value = false
        if (_error.value == null) _lastCommitted.value = inserted.toString()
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
