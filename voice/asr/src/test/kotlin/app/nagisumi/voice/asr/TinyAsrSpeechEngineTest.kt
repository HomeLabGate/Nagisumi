// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.models.PackStore
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class TinyAsrSpeechEngineTest {

    @get:Rule val tmp = TemporaryFolder()

    private class FakeApi : TinyAsrApi {
        override var isAvailable = true
        override var loadError: String? = null
        var loadCalls = 0
        var loadThreads = 0
        var freedHandles = 0
        var sessionLangs: String? = null
        var sessionBeam = 0
        val pushSizes = ArrayList<Int>()
        var finishCalls = 0
        val sessionFreed = CountDownLatch(1)
        var transcribeBeam = 0
        val pushEvents = ArrayDeque<String>()
        var finishEvents = "[]"

        override fun pinBigCores(): Int = 4

        override fun load(asrPath: String, vadPath: String, threads: Int): Long {
            loadCalls++
            loadThreads = threads
            return 42
        }

        override fun free(handle: Long) {
            freedHandles++
        }

        override fun sessionNew(handle: Long, langs: String, beam: Int, lowCpu: Boolean): Long {
            sessionLangs = langs
            sessionBeam = beam
            return 7
        }

        override fun sessionPush(session: Long, pcm: FloatArray): String {
            pushSizes.add(pcm.size)
            return pushEvents.removeFirstOrNull() ?: "[]"
        }

        override fun sessionFinish(session: Long): String {
            finishCalls++
            return finishEvents
        }

        override fun sessionFree(session: Long) {
            sessionFreed.countDown()
        }

        override fun transcribe(handle: Long, pcm: FloatArray, langs: String?, beam: Int): String {
            transcribeBeam = beam
            return "en\n[{\"text\":\"whole\",\"start\":0.0,\"end\":0.5}," +
                "{\"text\":\"recording\",\"start\":0.5,\"end\":1.0}]"
        }
    }

    /** A PackStore whose default English pack and VAD look installed. */
    private fun installedStore(): PackStore {
        val dir = tmp.newFolder("models")
        val pack = ModelPacks.all.first { it.id == ModelPacks.DEFAULT_ENGLISH_PACK }
        File(dir, "${pack.id}.tzf").writeBytes(byteArrayOf(1))
        File(dir, "${pack.id}.tzf.sha256").writeText(pack.sha256)
        File(dir, "silero_vad.onnx").writeBytes(byteArrayOf(2))
        File(dir, "silero_vad.onnx.sha256").writeText(ModelPacks.vad.sha256)
        return PackStore(dir)
    }

    private fun engine(api: FakeApi, store: PackStore = installedStore()) =
        TinyAsrSpeechEngine(store, ModelPacks.DEFAULT_ENGLISH_PACK, api)

    @Test
    fun prepare_unavailableNative_neverCallsNative() = runTest {
        val api = FakeApi().apply {
            isAvailable = false
            loadError = "no .so"
        }
        val result = engine(api).prepare()
        assertTrue(result is Outcome.Err)
        assertEquals(0, api.loadCalls)
    }

    @Test
    fun prepare_packNotInstalled_errors() = runTest {
        val api = FakeApi()
        val result = engine(api, PackStore(tmp.newFolder("empty"))).prepare()
        assertTrue(result is Outcome.Err)
        assertEquals(0, api.loadCalls)
    }

    @Test
    fun transcribe_groupsFramesAndMapsEvents() = runTest {
        val api = FakeApi()
        api.pushEvents.addAll(
            listOf(
                """[{"type":"partial","open":[{"text":"hel","start":0.0,"end":0.1}],"tail":[]}]""",
                """[{"type":"commit","words":[{"text":"hello","start":0.0,"end":0.4}]},
                   {"type":"eou","at":1.0,"p":0.93}]""",
            ),
        )
        api.finishEvents =
            """[{"type":"commit","words":[{"text":"world","start":1.0,"end":1.4}]}]"""
        val engine = engine(api)
        assertTrue(engine.prepare() is Outcome.Ok)
        assertEquals(4, api.loadThreads)

        // Ten 20 ms frames (320 samples) make two ~100 ms blocks.
        val events = engine.transcribe(flowOf(*Array(10) { ShortArray(320) { 100 } })).toList()

        assertEquals(listOf(1600, 1600), api.pushSizes)
        assertEquals("en", api.sessionLangs)
        assertEquals(1, api.sessionBeam)
        assertEquals(
            listOf(
                AsrEvent.Partial("hel"),
                AsrEvent.Commit("hello"),
                AsrEvent.EndOfTurn(0.93f),
                AsrEvent.Commit("world"),
                AsrEvent.Final("hello world"),
            ),
            events,
        )
        assertEquals(1, api.finishCalls)
        assertTrue(api.sessionFreed.await(2, TimeUnit.SECONDS))
    }

    @Test
    fun transcribe_cancelFinishesAndFreesSession() = runBlocking {
        val api = FakeApi()
        val engine = engine(api)
        assertTrue(engine.prepare() is Outcome.Ok)
        val frames = flow {
            emit(ShortArray(320))
            awaitCancellation()
        }
        val job = launch { engine.transcribe(frames).toList() }
        // Let the session start and consume the first frame, then stop.
        delay(200)
        job.cancel()
        job.join()
        assertTrue(api.sessionFreed.await(2, TimeUnit.SECONDS))
        assertEquals(1, api.finishCalls)
    }

    @Test
    fun transcribeWav_usesWholeRecordingPath() = runTest {
        val api = FakeApi()
        val wav = ByteArray(44 + 3200)
        val result = engine(api).transcribeWav(wav, beam = 4)
        assertEquals(Outcome.Ok("whole recording"), result)
        assertEquals(4, api.transcribeBeam)
    }
}
