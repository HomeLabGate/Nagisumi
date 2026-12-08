// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import app.nagisumi.core.common.Outcome
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerSpeechEngineTest {

    private fun engine(baseUrl: String) = ServerSpeechEngine(
        ResolvedProfile(
            profile = ServerProfile(
                name = "Test",
                baseUrl = baseUrl,
                authType = AuthType.BEARER,
                sttModel = "whisper-test",
            ),
            secrets = ProfileSecrets(bearerToken = "tok-123"),
        ),
    )

    @Test
    fun transcribe_buffersFramesAndEmitsOneFinal() = runTest {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse.Builder()
                    .body("""{"text":"hello nagisumi","language":"en"}""")
                    .build(),
            )
            server.start()
            val engine = engine(server.url("/").toString())
            assertTrue(engine.prepare() is Outcome.Ok)

            val events = engine.transcribe(
                flowOf(ShortArray(1600) { 100 }, ShortArray(1600) { -100 }),
            ).toList()

            assertEquals(listOf(AsrEvent.Final("hello nagisumi")), events)
            val request = server.takeRequest()
            assertEquals("/v1/audio/transcriptions", request.url.encodedPath)
            assertEquals("Bearer tok-123", request.headers["Authorization"])
            val body = request.body?.readUtf8().orEmpty()
            assertTrue(body.contains("whisper-test"))
        }
    }

    @Test
    fun transcribe_serverErrorEmitsError() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse.Builder().code(401).body("nope").build())
            server.start()
            val events = engine(server.url("/").toString())
                .transcribe(flowOf(ShortArray(160) { 1 })).toList()
            assertEquals(1, events.size)
            val error = events.single() as AsrEvent.Error
            assertTrue(error.message.contains("401"))
        }
    }

    @Test
    fun transcribe_noAudioEmitsError() = runTest {
        val events = engine("https://stt.example.com")
            .transcribe(flowOf()).toList()
        assertEquals(listOf(AsrEvent.Error("No audio recorded.")), events)
    }

    @Test
    fun prepare_rejectsPublicHttpUrl() = runTest {
        val result = engine("http://example.com:8010").prepare()
        assertTrue(result is Outcome.Err)
    }
}
