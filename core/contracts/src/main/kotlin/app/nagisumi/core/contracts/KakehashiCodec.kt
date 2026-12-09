// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.contracts

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** Paired state reported by Kakehashi's `status` capability. */
data class KakehashiStatus(
    val paired: Boolean,
    val capabilities: List<String>,
    val providerConfigured: Boolean,
)

/** A decoded protocol v1 response; decoding never throws to its caller. */
sealed interface KakehashiResponse {
    val requestId: String

    data class Status(
        override val requestId: String,
        val status: KakehashiStatus,
    ) : KakehashiResponse

    data class Error(
        override val requestId: String,
        val errorCode: String,
    ) : KakehashiResponse

    data class Invalid(
        override val requestId: String = "",
    ) : KakehashiResponse
}

/**
 * Pure JSON codec for the Kakehashi protocol, kept in :core:contracts so it
 * is JVM-testable. The bound-service client module (:ai:kakehashi-client)
 * is the next step and will use this codec unchanged. See docs/KAKEHASHI.md.
 */
object KakehashiCodec {
    private val uuidPattern = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-" +
            "[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
    )

    fun encodeStatusRequest(requestId: String): String =
        encodeRequest(requestId, KakehashiContract.CAPABILITY_STATUS)

    fun encodeChatRequest(requestId: String, text: String): String {
        require(text.isNotBlank()) { "Chat text is required" }
        require(text.length <= KakehashiContract.MAX_CHAT_INPUT_CHARS) {
            "Chat text exceeds the protocol limit"
        }
        return encodeRequest(requestId, KakehashiContract.CAPABILITY_CHAT) {
            put("text", text)
        }
    }

    fun encodeRewriteRequest(
        requestId: String,
        text: String,
        style: String,
        instruction: String? = null,
    ): String {
        require(text.isNotBlank()) { "Rewrite text is required" }
        require(text.length <= KakehashiContract.MAX_REWRITE_INPUT_CHARS) {
            "Rewrite text exceeds the protocol limit"
        }
        require(style in KakehashiContract.rewriteStyles) {
            "Unknown rewrite style"
        }
        return encodeRequest(requestId, KakehashiContract.CAPABILITY_REWRITE) {
            put("text", text)
            put("style", style)
            if (!instruction.isNullOrBlank()) put("instruction", instruction)
        }
    }

    fun decodeResponse(payload: String?): KakehashiResponse {
        if (payload.isNullOrBlank()) return KakehashiResponse.Invalid()
        val root = try {
            Json.parseToJsonElement(payload) as? JsonObject
        } catch (error: Exception) {
            null
        } ?: return KakehashiResponse.Invalid()
        val requestId = root.string("requestId") ?: ""
        if (root.int("protocolVersion") != KakehashiContract.PROTOCOL_VERSION) {
            return KakehashiResponse.Invalid(requestId)
        }
        val ok = root.boolean("ok") ?: return KakehashiResponse.Invalid(requestId)
        if (!ok) {
            val errorCode = root.string("error")
            return if (errorCode != null &&
                KakehashiContract.isErrorCode(errorCode)
            ) {
                KakehashiResponse.Error(requestId, errorCode)
            } else {
                KakehashiResponse.Invalid(requestId)
            }
        }
        val paired = root.boolean("paired")
            ?: return KakehashiResponse.Invalid(requestId)
        val providerConfigured = root.boolean("providerConfigured")
            ?: return KakehashiResponse.Invalid(requestId)
        val capabilities = (root["capabilities"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            ?.filter { KakehashiContract.isCapability(it) }
            ?: return KakehashiResponse.Invalid(requestId)
        return KakehashiResponse.Status(
            requestId = requestId,
            status = KakehashiStatus(paired, capabilities, providerConfigured),
        )
    }

    private fun encodeRequest(
        requestId: String,
        capability: String,
        extra: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit = {},
    ): String {
        require(uuidPattern.matches(requestId)) { "Request id must be a UUID" }
        return buildJsonObject {
            put("protocolVersion", KakehashiContract.PROTOCOL_VERSION)
            put("requestId", requestId)
            put("capability", capability)
            extra()
        }.toString()
    }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()

    private fun JsonObject.boolean(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull()
}
