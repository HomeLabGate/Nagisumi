// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

import java.lang.Character.UnicodeScript

/**
 * Cleans up the classic speech-model failure modes before any other
 * processing: runaway repeat loops ("that that that ...") and words in a
 * script the user never asked for. Short, legitimate repeats such as
 * "very very" or "no no" are kept.
 */
data class GuardResult(
    val text: String,
    val original: String,
    val hadRepeatLoop: Boolean = false,
    val droppedForeignScript: Boolean = false,
) {
    val removedChars: Int get() = (original.length - text.length).coerceAtLeast(0)

    /** Heavy repetition, a dropped foreign word, or a quarter removed. */
    val isSuspicious: Boolean
        get() = hadRepeatLoop || droppedForeignScript ||
            (original.isNotBlank() && removedChars * 4 >= original.length)

    /** Lower is cleaner. Used to pick among fallback re-transcriptions. */
    val damage: Int
        get() = removedChars + (if (hadRepeatLoop) 1_000 else 0) +
            (if (droppedForeignScript) 500 else 0)
}

object TranscriptGuard {
    /** A single word repeated this many times in a row is a loop. */
    const val WORD_LOOP_MIN = 4

    /** A phrase repeated this many times in a row is a loop. */
    const val PHRASE_LOOP_MIN = 3
    const val MAX_PHRASE_WORDS = 10
    private const val CHAR_UNIT_MIN_REPEATS = 4
    private const val CHAR_RUN_MAX = 3

    fun clean(
        text: String,
        languages: Set<Language> = setOf(Language.EN),
        enabled: Boolean = true,
    ): String = inspect(text, languages, enabled).text

    fun inspect(
        text: String,
        languages: Set<Language> = setOf(Language.EN),
        enabled: Boolean = true,
    ): GuardResult {
        if (!enabled || text.isBlank()) return GuardResult(text = text, original = text)
        var hadRepeatLoop = false
        var droppedForeignScript = false
        val lines = text.split('\n').map { line ->
            var words = line.split(Regex("\\s+")).filter { it.isNotEmpty() }
            val afterChars = words.map { collapseCharLoops(it) }
            if (afterChars != words) hadRepeatLoop = true
            words = afterChars
            val afterScripts = filterScripts(words, languages)
            if (afterScripts.size < words.size) droppedForeignScript = true
            words = afterScripts
            val afterLoops = collapseWordLoops(words)
            if (afterLoops.size < words.size) hadRepeatLoop = true
            afterLoops.joinToString(" ")
        }
        val cleaned = lines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
        return GuardResult(
            text = cleaned,
            original = text,
            hadRepeatLoop = hadRepeatLoop,
            droppedForeignScript = droppedForeignScript,
        )
    }

    // ---- repeated words and phrases ----

    private fun key(word: String): String =
        word.filter { it.isLetterOrDigit() }.lowercase().ifEmpty { word }

    fun collapseWordLoops(words: List<String>): List<String> {
        var current = words
        for (n in 1..MAX_PHRASE_WORDS) {
            current = collapseNgram(current, n)
        }
        return current
    }

    private fun collapseNgram(words: List<String>, n: Int): List<String> {
        val min = if (n == 1) WORD_LOOP_MIN else PHRASE_LOOP_MIN
        if (words.size < n * min) return words
        val keys = words.map { key(it) }
        val out = ArrayList<String>(words.size)
        var i = 0
        while (i < words.size) {
            var reps = 1
            if (i + n <= words.size) {
                while (i + (reps + 1) * n <= words.size &&
                    (0 until n).all { k -> keys[i + k] == keys[i + reps * n + k] }
                ) {
                    reps++
                }
            }
            if (reps >= min) {
                // Keep one copy; a trailing partial copy is part of the loop.
                for (k in 0 until n) out.add(words[i + k])
                i += reps * n
                var partial = 0
                while (i + partial < words.size && partial < n - 1 &&
                    keys[i + partial] == keys[i - n + partial]
                ) {
                    partial++
                }
                i += partial
            } else {
                out.add(words[i])
                i++
            }
        }
        return out
    }

    // ---- character loops inside a word ----

    private val unitLoop = Regex(
        "(.{2,8}?)\\1{${CHAR_UNIT_MIN_REPEATS - 1},}",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val charRun = Regex("(\\p{L})\\1{${CHAR_RUN_MAX + 1},}")

    fun collapseCharLoops(word: String): String {
        if (word.length < 8) {
            return charRun.replace(word) { it.groupValues[1].repeat(CHAR_RUN_MAX) }
        }
        val result = StringBuilder()
        var pos = 0
        while (pos < word.length) {
            val match = unitLoop.find(word, pos)
            if (match == null) {
                result.append(word, pos, word.length)
                break
            }
            result.append(word, pos, match.range.first)
            val unit = match.groupValues[1]
            result.append(unit)
            var end = match.range.last + 1
            // Drop a cut-off partial copy of the unit at the end of the loop.
            var p = 0
            while (end + p < word.length && p < unit.length - 1 &&
                word[end + p] == unit[p]
            ) {
                p++
            }
            end += p
            pos = end
        }
        return charRun.replace(result.toString()) {
            it.groupValues[1].repeat(CHAR_RUN_MAX)
        }
    }

    // ---- stray scripts ----

    private fun allowedScripts(languages: Set<Language>): Set<UnicodeScript> {
        val scripts = mutableSetOf<UnicodeScript>()
        for (language in languages) when (language) {
            // More languages add their scripts here as they land.
            Language.EN -> scripts += UnicodeScript.LATIN
        }
        return scripts
    }

    private fun filterScripts(words: List<String>, languages: Set<Language>): List<String> {
        if (languages.isEmpty()) return words
        val scripts = allowedScripts(languages)
        return words.filter { word ->
            word.none { c ->
                if (!c.isLetter()) return@none false
                val script = UnicodeScript.of(c.code)
                when {
                    // English dictation: plain Latin only, no stray diacritics.
                    script == UnicodeScript.LATIN ->
                        UnicodeScript.LATIN !in scripts || c.code > 0x7F
                    script == UnicodeScript.COMMON ||
                        script == UnicodeScript.INHERITED -> false
                    else -> script !in scripts
                }
            }
        }
    }
}
