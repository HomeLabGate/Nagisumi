// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite.rules

import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.core.StyleFormatter
import app.nagisumi.voice.core.TranscriptGuard
import app.nagisumi.voice.core.WritingStyle
import app.nagisumi.voice.rewrite.RewriteEngine
import app.nagisumi.voice.rewrite.RewriteStyle

/**
 * Instant, deterministic rewrites with no model: [RewriteStyle.FIX] tidies
 * dictated text and [RewriteStyle.LIST] turns sentences into bullets.
 * Pure logic, so it is JVM-testable and always available as the fallback
 * when no LLM engine is installed.
 */
class RuleRewriteEngine : RewriteEngine {

    override val supports: Set<RewriteStyle> =
        setOf(RewriteStyle.FIX, RewriteStyle.LIST)

    override suspend fun rewrite(
        text: String,
        style: RewriteStyle,
        instruction: String?,
    ): Outcome<String> {
        if (text.isBlank()) {
            return Outcome.Err(
                IllegalArgumentException("Nothing to rewrite"),
                "Nothing to rewrite",
            )
        }
        return when (style) {
            RewriteStyle.FIX -> Outcome.Ok(fix(text))
            RewriteStyle.LIST -> Outcome.Ok(list(text))
            else -> Outcome.Err(
                UnsupportedOperationException("Rule engine cannot do $style"),
                "This style needs the on-device model",
            )
        }
    }

    companion object {
        /**
         * Cleanup rules from `:voice:core` (repeat loops, stray scripts,
         * capitalisation and final punctuation via [StyleFormatter]),
         * plus whitespace/punctuation spacing and doubled-word removal.
         * Words themselves are never changed.
         */
        fun fix(text: String): String {
            var t = TranscriptGuard.clean(text)
            t = t.lines().joinToString("\n") { line ->
                line.replace(Regex("\\s+"), " ")
                    .replace(Regex("\\s+([,.!?;:])"), "$1")
                    .trim()
            }.replace(Regex("\n{3,}"), "\n\n").trim()
            t = removeDoubledWords(t)
            t = capitaliseSentences(t)
            return StyleFormatter.apply(t, WritingStyle.FORMAL)
        }

        /** Splits sentences (and existing lines) into `- ` bullets. */
        fun list(text: String): String {
            val items = text.lines()
                .flatMap { line -> line.split(Regex("(?<=[.!?])\\s+")) }
                .map { it.trim().removePrefix("- ").trim() }
                .filter { it.isNotEmpty() }
                .map {
                    val s = capitaliseSentences(it)
                    if (s.endsWith('.') && !s.endsWith("..")) s.dropLast(1) else s
                }
            return items.joinToString("\n") { "- $it" }
        }

        private fun removeDoubledWords(text: String): String {
            val out = ArrayList<String>()
            for (word in text.split(' ')) {
                val key = word.filter { it.isLetterOrDigit() }.lowercase()
                val prevKey = out.lastOrNull()
                    ?.filter { it.isLetterOrDigit() }?.lowercase()
                // Keep the first copy; a repeat carrying the sentence
                // punctuation ("the the.") keeps that punctuation.
                if (key.isNotEmpty() && key == prevKey) {
                    val punct = word.takeLastWhile { it in ".!?;:" }
                    if (punct.isNotEmpty() &&
                        out.last().none { it in ".!?;:" }
                    ) {
                        out[out.lastIndex] = out.last() + punct
                    }
                    continue
                }
                out.add(word)
            }
            return out.joinToString(" ")
        }

        private fun capitaliseSentences(text: String): String {
            val sb = StringBuilder(text.length)
            var capitaliseNext = true
            for (c in text) {
                when {
                    capitaliseNext && c.isLetter() -> {
                        sb.append(c.uppercaseChar())
                        capitaliseNext = false
                    }
                    else -> sb.append(c)
                }
                if (c in ".!?\n") capitaliseNext = true
                // A digit after the mark ("3.5 apples") is no sentence start.
                if (c.isDigit()) capitaliseNext = false
            }
            // Standalone "i" is always "I" in English.
            return sb.toString().replace(Regex("(?<=^|\\s)i(?=[\\s,.!?;:'’]|$)"), "I")
        }
    }
}
