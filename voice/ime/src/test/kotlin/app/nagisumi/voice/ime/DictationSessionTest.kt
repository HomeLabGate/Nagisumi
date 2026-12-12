// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.asr.AsrEvent
import app.nagisumi.voice.asr.SpeechEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DictationSessionTest {

    private class FakeEngine(
        private val script: suspend FlowCollector<AsrEvent>.(
            frames: Flow<ShortArray>,
        ) -> Unit,
    ) : SpeechEngine {
        override val id = "fake"
        override suspend fun prepare(): Outcome<Unit> = Outcome.Ok(Unit)
        override fun transcribe(frames: Flow<ShortArray>): Flow<AsrEvent> = flow {
            script(frames)
        }
        override fun release() = Unit
    }

    /** A mic that stays open until the session stops it. */
    private fun micFrames(): Flow<ShortArray> = flow {
        emit(ShortArray(320))
        kotlinx.coroutines.awaitCancellation()
    }

    private class FakeSink(var before: String? = null) : DictationSink {
        val composing = ArrayList<String>()
        val committed = ArrayList<String>()
        var cleared = 0
        override fun textBeforeCursor(): String? = before
        override fun setComposing(text: String) {
            composing.add(text)
        }
        override fun commit(text: String) {
            committed.add(text)
            before = (before ?: "") + text
        }
        override fun clearComposing() {
            cleared++
        }
    }

    @Test
    fun `partial composes, commit commits with spacing, final adds the remainder`() = runTest {
        val sink = FakeSink(before = "Say")
        val engine = FakeEngine { frames ->
            emit(AsrEvent.Partial("hello"))
            emit(AsrEvent.Partial("hello world"))
            frames.collect { }
            emit(AsrEvent.Commit("hello world."))
            emit(AsrEvent.Final("hello world. Again"))
        }
        val session = DictationSession(
            scope = this,
            engine = engine,
            frames = { micFrames() },
            sink = sink,
        )
        session.start()
        assertEquals(DictationSession.State.Listening, session.state.value)
        runCurrent()
        session.stop()
        assertEquals(DictationSession.State.Finishing, session.state.value)
        advanceUntilIdle()

        assertEquals(DictationSession.State.Idle, session.state.value)
        assertEquals(listOf("hello", "hello world"), sink.composing)
        assertEquals(listOf(" hello world.", " Again"), sink.committed)
        assertEquals(1, sink.cleared)
        assertEquals("hello world. Again", session.transcript.value)
        assertNull(session.error.value)
    }

    @Test
    fun `final alone commits the whole text once`() = runTest {
        val sink = FakeSink()
        val engine = FakeEngine { frames ->
            frames.collect { }
            emit(AsrEvent.Final("just this"))
        }
        val session = DictationSession(this, engine, { micFrames() }, sink)
        session.toggle()
        runCurrent()
        session.toggle()
        advanceUntilIdle()
        assertEquals(listOf("just this"), sink.committed)
        assertEquals(DictationSession.State.Idle, session.state.value)
    }

    @Test
    fun `error surfaces, clears composing and returns to idle`() = runTest {
        val sink = FakeSink()
        val engine = FakeEngine {
            emit(AsrEvent.Partial("hel"))
            emit(AsrEvent.Error("pack missing"))
        }
        val session = DictationSession(this, engine, { micFrames() }, sink)
        session.start()
        advanceUntilIdle()
        assertEquals("pack missing", session.error.value)
        assertEquals(listOf("hel"), sink.composing)
        assertEquals(1, sink.cleared)
        assertEquals(DictationSession.State.Idle, session.state.value)
    }

    @Test
    fun `cancel abandons the session and clears composing`() = runTest {
        val sink = FakeSink()
        val engine = FakeEngine { frames ->
            frames.collect { }
            emit(AsrEvent.Final("never committed"))
        }
        val session = DictationSession(
            this,
            engine,
            { micFrames() },
            sink,
        )
        session.start()
        runCurrent()
        session.cancel()
        advanceUntilIdle()
        assertEquals(DictationSession.State.Idle, session.state.value)
        assertEquals(emptyList<String>(), sink.committed)
        assertEquals(1, sink.cleared)
    }

    @Test
    fun `trailing silence auto-stops after speech`() = runTest {
        val sink = FakeSink()
        val engine = FakeEngine { frames ->
            frames.collect { }
            emit(AsrEvent.Final("hello"))
        }
        val loud = ShortArray(320) { 4_000 }
        val quiet = ShortArray(320)
        val session = DictationSession(
            scope = this,
            engine = engine,
            frames = {
                flow {
                    repeat(20) { emit(loud) }
                    repeat(120) { emit(quiet) }
                    kotlinx.coroutines.awaitCancellation()
                }
            },
            sink = sink,
        )
        session.start()
        advanceUntilIdle()
        assertEquals(listOf("hello"), sink.committed)
        assertEquals(DictationSession.State.Idle, session.state.value)
    }

    @Test
    fun `likely end of turn auto-stops after a pause`() = runTest {
        val sink = FakeSink()
        val engine = FakeEngine { frames ->
            emit(AsrEvent.EndOfTurn(0.9f))
            frames.collect { }
            emit(AsrEvent.Final("done"))
        }
        val session = DictationSession(this, engine, { micFrames() }, sink)
        session.start()
        runCurrent()
        assertEquals(DictationSession.State.Listening, session.state.value)
        advanceTimeBy(900)
        runCurrent()
        advanceUntilIdle()
        assertEquals(listOf("done"), sink.committed)
        assertEquals(DictationSession.State.Idle, session.state.value)
    }

    @Test
    fun `command mode keeps selection untouched and reports instruction`() = runTest {
        val sink = FakeSink()
        val engine = FakeEngine { frames ->
            emit(AsrEvent.Partial("make it"))
            frames.collect { }
            emit(AsrEvent.Commit("make it formal"))
            emit(AsrEvent.Final("make it formal"))
        }
        var command: Pair<String, String>? = null
        val session = DictationSession(
            scope = this,
            engine = engine,
            frames = { micFrames() },
            sink = sink,
            onCommand = { selection, instruction -> command = selection to instruction },
        )
        session.start("hello there")
        assertEquals(true, session.editingSelection.value)
        runCurrent()
        session.stop()
        advanceUntilIdle()

        assertEquals("hello there" to "make it formal", command)
        assertEquals(emptyList<String>(), sink.composing)
        assertEquals(emptyList<String>(), sink.committed)
        assertEquals(0, sink.cleared)
        assertEquals(false, session.editingSelection.value)
        assertEquals("", session.lastCommitted.value)
        assertEquals(DictationSession.State.Idle, session.state.value)
    }

    @Test
    fun `empty selection stays plain dictation`() = runTest {
        val sink = FakeSink()
        val engine = FakeEngine { frames ->
            frames.collect { }
            emit(AsrEvent.Final("just this"))
        }
        var commanded = false
        val session = DictationSession(
            scope = this,
            engine = engine,
            frames = { micFrames() },
            sink = sink,
            onCommand = { _, _ -> commanded = true },
        )
        session.start("")
        assertEquals(false, session.editingSelection.value)
        runCurrent()
        session.stop()
        advanceUntilIdle()
        assertEquals(listOf("just this"), sink.committed)
        assertEquals(false, commanded)
    }

    @Test
    fun `session limit auto-stops`() = runTest {
        val sink = FakeSink()
        val engine = FakeEngine { frames ->
            frames.collect { }
            emit(AsrEvent.Final("long"))
        }
        val session = DictationSession(
            scope = this,
            engine = engine,
            frames = { micFrames() },
            sink = sink,
            settings = { VoiceSettings(sessionLimitSeconds = 60) },
        )
        session.start()
        runCurrent()
        advanceTimeBy(61_000)
        runCurrent()
        advanceUntilIdle()
        assertEquals(listOf("long"), sink.committed)
        assertEquals(DictationSession.State.Idle, session.state.value)
    }

    @Test
    fun `cancelled collector cannot finish the next recording`() = runTest {
        val engine = FakeEngine { frames -> frames.collect { } }
        val session = DictationSession(this, engine, { micFrames() }, FakeSink())
        session.start()
        runCurrent()
        session.cancel()
        session.start()
        runCurrent()
        assertEquals(DictationSession.State.Listening, session.state.value)
        session.cancel()
    }

    @Test
    fun `early final releases mic and field change clears transcript`() = runTest {
        var released = false
        val frames = flow<ShortArray> {
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                released = true
            }
        }
        val engine = FakeEngine { emit(AsrEvent.Final("hello")) }
        val session = DictationSession(this, engine, { frames }, FakeSink())
        session.start()
        runCurrent()
        assertEquals(true, released)
        session.clearLastCommitted()
        assertEquals("", session.transcript.value)
        assertEquals("", session.lastCommitted.value)
    }
}
