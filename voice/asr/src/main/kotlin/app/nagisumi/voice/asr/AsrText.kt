// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.asr

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AsrWord(
    val text: String,
    val start: Double = 0.0,
    val end: Double = 0.0,
    val join: Boolean = false,
)

/** Pure text handling for tinyasr results; WAV decoding lives in `:voice:audio` (Pcm16). */
object AsrText {
    private val json = Json { ignoreUnknownKeys = true }

    /** Joins tinyasr words: spaces between, none before a "join" word or after a break. */
    fun join(wordsJson: String): String {
        val words = runCatching { json.decodeFromString<List<AsrWord>>(wordsJson) }
            .getOrDefault(emptyList())
        return join(words)
    }

    /** Joins already-parsed [words] with the same spacing rules as [join] on JSON. */
    fun join(words: List<AsrWord>): String {
        val sb = StringBuilder()
        for (w in words) {
            val t = w.text
            if (t.isEmpty()) continue
            val needsSpace = sb.isNotEmpty() && !w.join && !sb.endsWith("\n") && !t.startsWith("\n")
            if (needsSpace) sb.append(' ')
            sb.append(t)
        }
        return sb.toString().trim()
    }

    /** Splits the native result "<lang>\n[words]" into the language code and the joined text. */
    fun parse(result: String): Pair<String?, String> {
        val nl = result.indexOf('\n')
        if (nl < 0) return null to ""
        val lang = result.substring(0, nl).trim().ifEmpty { null }
        return lang to join(result.substring(nl + 1))
    }
}
