// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** One event from a tinyasr live session (see native/tinyasr/include/tinyasr.h). */
sealed interface TinyEvent {
    /** Final words, appended to what was committed before. */
    data class Commit(val words: List<AsrWord>) : TinyEvent

    /** Replaces all committed words of the session (paragraph formatting at finish). */
    data class Replace(val words: List<AsrWord>) : TinyEvent

    /** Words not final yet; replaces the previous partial. */
    data class Partial(val open: List<AsrWord>, val tail: List<AsrWord>) : TinyEvent

    /** The recognizer switched to this language. */
    data class Language(val lang: String) : TinyEvent

    /** End-of-turn head at a pause: [p] above 0.5 means the sentence ends. */
    data class Eou(val at: Double, val p: Float) : TinyEvent
}

/** Parses the JSON event array tinyasr_session_push/finish return. Pure Kotlin. */
object SessionEvents {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(eventsJson: String): List<TinyEvent> {
        val array = runCatching { json.parseToJsonElement(eventsJson).jsonArray }
            .getOrNull() ?: return emptyList()
        return array.mapNotNull { element ->
            val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
            when (obj.string("type")) {
                "commit" -> TinyEvent.Commit(obj.words("words"))
                "replace" -> TinyEvent.Replace(obj.words("words"))
                "partial" -> TinyEvent.Partial(obj.words("open"), obj.words("tail"))
                "language" -> obj.string("lang")?.let { TinyEvent.Language(it) }
                "eou" -> TinyEvent.Eou(
                    at = obj["at"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                    p = obj["p"]?.jsonPrimitive?.floatOrNull ?: 0f,
                )
                else -> null
            }
        }
    }

    private fun JsonObject.string(key: String): String? =
        runCatching { this[key]?.jsonPrimitive?.content }.getOrNull()

    private fun JsonObject.words(key: String): List<AsrWord> {
        val array = runCatching { this[key]?.jsonArray }.getOrNull() ?: return emptyList()
        return array.mapNotNull { element ->
            val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
            val text = obj.string("text") ?: return@mapNotNull null
            AsrWord(
                text = text,
                start = obj["start"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                end = obj["end"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                join = obj["join"]?.jsonPrimitive?.content == "true",
            )
        }
    }
}
