// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KakehashiCodecTest {
    private val requestId = "123e4567-e89b-12d3-a456-426614174000"

    @Test
    fun encodesStatusRequest() {
        val payload = KakehashiCodec.encodeStatusRequest(requestId)
        assertTrue(payload.contains("\"protocolVersion\":1"))
        assertTrue(payload.contains("\"requestId\":\"$requestId\""))
        assertTrue(payload.contains("\"capability\":\"status\""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonUuidRequestId() {
        KakehashiCodec.encodeStatusRequest("not-a-uuid")
    }

    @Test
    fun encodesRewriteRequest() {
        val payload = KakehashiCodec.encodeRewriteRequest(
            requestId = requestId,
            text = "hello",
            style = "FIX",
        )
        assertTrue(payload.contains("\"capability\":\"rewrite\""))
        assertTrue(payload.contains("\"style\":\"FIX\""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOversizeRewrite() {
        KakehashiCodec.encodeRewriteRequest(
            requestId = requestId,
            text = "x".repeat(KakehashiContract.MAX_REWRITE_INPUT_CHARS + 1),
            style = "FIX",
        )
    }

    @Test
    fun decodesStatusResponse() {
        val response = KakehashiCodec.decodeResponse(
            """
            {"protocolVersion":1,"requestId":"$requestId","ok":true,
             "paired":true,"capabilities":["status","rewrite","tools"],
             "providerConfigured":true}
            """.trimIndent(),
        )
        val status = (response as KakehashiResponse.Status).status
        assertEquals(requestId, response.requestId)
        assertTrue(status.paired)
        assertTrue(status.providerConfigured)
        // Unknown capabilities are dropped, never trusted.
        assertEquals(listOf("status", "rewrite"), status.capabilities)
    }

    @Test
    fun decodesTypedError() {
        val response = KakehashiCodec.decodeResponse(
            """
            {"protocolVersion":1,"requestId":"$requestId","ok":false,
             "error":"PAIRING_REQUIRED"}
            """.trimIndent(),
        )
        assertEquals(
            KakehashiResponse.Error(requestId, "PAIRING_REQUIRED"),
            response,
        )
    }

    @Test
    fun decodesNotImplementedError() {
        val response = KakehashiCodec.decodeResponse(
            """
            {"protocolVersion":1,"requestId":"$requestId","ok":false,
             "error":"NOT_IMPLEMENTED"}
            """.trimIndent(),
        )
        assertEquals(
            KakehashiResponse.Error(requestId, "NOT_IMPLEMENTED"),
            response,
        )
    }

    @Test
    fun invalidPayloadsDecodeToInvalid() {
        assertTrue(KakehashiCodec.decodeResponse(null) is KakehashiResponse.Invalid)
        assertTrue(
            KakehashiCodec.decodeResponse("not json") is KakehashiResponse.Invalid,
        )
        assertTrue(
            KakehashiCodec.decodeResponse(
                """{"protocolVersion":99,"requestId":"$requestId","ok":true}""",
            ) is KakehashiResponse.Invalid,
        )
        assertTrue(
            KakehashiCodec.decodeResponse(
                """{"protocolVersion":1,"requestId":"$requestId","ok":false,
                    "error":"SOMETHING_ELSE"}""",
            ) is KakehashiResponse.Invalid,
        )
    }
}
