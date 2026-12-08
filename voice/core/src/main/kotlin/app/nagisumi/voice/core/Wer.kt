// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.core

/**
 * Word error rate for the ASR benchmark (task 077): word-level Levenshtein
 * distance between reference and hypothesis over the reference word count,
 * after lowercasing and stripping punctuation from both sides. Pure, so the
 * benchmark numbers are reproducible in unit tests.
 */
object Wer {

    /**
     * WER of [hyp] against [ref] as a fraction (0.1 means 10 percent). An
     * empty reference scores 0 when the hypothesis is empty too and 1
     * otherwise, since there is no reference length to divide by.
     */
    fun compute(ref: String, hyp: String): Double {
        val reference = words(ref)
        val hypothesis = words(hyp)
        if (reference.isEmpty()) return if (hypothesis.isEmpty()) 0.0 else 1.0
        return distance(reference, hypothesis).toDouble() / reference.size
    }

    /** Lowercase, drop punctuation, split on whitespace. Apostrophes stay inside words. */
    fun words(text: String): List<String> =
        text.lowercase()
            .map { ch -> if (ch.isLetterOrDigit() || ch == '\'' || ch.isWhitespace()) ch else ' ' }
            .joinToString("")
            .split(Regex("\\s+"))
            .map { it.trim('\'') }
            .filter { it.isNotEmpty() }

    /** Classic two-row Levenshtein over word lists (substitution, deletion, insertion). */
    private fun distance(a: List<String>, b: List<String>): Int {
        var previous = IntArray(b.size + 1) { it }
        for (i in 1..a.size) {
            val current = IntArray(b.size + 1)
            current[0] = i
            for (j in 1..b.size) {
                val substitution = previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(substitution, previous[j] + 1, current[j - 1] + 1)
            }
            previous = current
        }
        return previous[b.size]
    }
}
