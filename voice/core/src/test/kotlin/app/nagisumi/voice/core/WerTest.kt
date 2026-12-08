// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.core

import org.junit.Assert.assertEquals
import org.junit.Test

class WerTest {

    @Test fun identicalTextScoresZero() {
        assertEquals(0.0, Wer.compute("the quick brown fox", "the quick brown fox"), EPS)
    }

    @Test fun caseAndPunctuationAreIgnored() {
        assertEquals(0.0, Wer.compute("Hello, world!", "hello world"), EPS)
        assertEquals(0.0, Wer.compute("It's fine.", "it's fine"), EPS)
    }

    @Test fun substitutionCountsOneWord() {
        assertEquals(0.25, Wer.compute("the quick brown fox", "the quick red fox"), EPS)
    }

    @Test fun deletionAndInsertionCount() {
        assertEquals(0.25, Wer.compute("the quick brown fox", "the brown fox"), EPS)
        assertEquals(0.25, Wer.compute("the quick brown fox", "the very quick brown fox"), EPS)
    }

    @Test fun emptyHypothesisScoresOne() {
        assertEquals(1.0, Wer.compute("hello there", ""), EPS)
    }

    @Test fun emptyReferenceEdgeCases() {
        assertEquals(0.0, Wer.compute("", ""), EPS)
        assertEquals(0.0, Wer.compute("  ", "?!"), EPS)
        assertEquals(1.0, Wer.compute("", "hello"), EPS)
    }

    @Test fun numbersAndHyphensNormalise() {
        assertEquals(0.0, Wer.compute("well-known fact 42", "well known fact 42"), EPS)
    }

    @Test fun wordsSplitAndTrim() {
        assertEquals(listOf("don't", "stop"), Wer.words("  Don't... stop! "))
    }

    private companion object {
        const val EPS = 1e-9
    }
}
