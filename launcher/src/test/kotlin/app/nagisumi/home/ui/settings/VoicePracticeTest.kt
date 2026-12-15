// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.asr.AsrEvent
import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.ime.DictationSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoicePracticeTest {
    private class FakeEngine : SpeechEngine {
        var releases = 0
        override val id = "fake"
        override suspend fun prepare(): Outcome<Unit> = Outcome.Ok(Unit)
        override fun transcribe(frames: Flow<ShortArray>): Flow<AsrEvent> = flow {
            emit(AsrEvent.Partial("Quiet"))
            frames.collect { }
            emit(AsrEvent.Commit("Quiet morning"))
            emit(AsrEvent.Final("Quiet morning"))
        }
        override fun release() { releases++ }
    }

    @Test
    fun `stop closes capture and final appears only once`() = runTest {
        val engine = FakeEngine()
        var microphoneClosed = false
        val practice = VoicePractice(this)
        practice.start({ engine }) {
            flow {
                try {
                    emit(ShortArray(320))
                    awaitCancellation()
                } finally {
                    microphoneClosed = true
                }
            }
        }
        runCurrent()
        assertEquals("Quiet", practice.state.value.text)
        practice.stop()
        advanceUntilIdle()
        assertEquals(DictationSession.State.Idle, practice.state.value.phase)
        assertEquals("Quiet morning", practice.state.value.text)
        assertEquals(true, microphoneClosed)
        assertEquals(1, engine.releases)
    }

    @Test
    fun `leaving cancels capture and drops the whole temporary field`() = runTest {
        val engine = FakeEngine()
        val practice = VoicePractice(this)
        practice.start({ engine }) { flow { awaitCancellation() } }
        runCurrent()
        practice.clear()
        advanceUntilIdle()
        assertEquals(PracticeState(), practice.state.value)
        assertEquals(1, engine.releases)
    }
}
