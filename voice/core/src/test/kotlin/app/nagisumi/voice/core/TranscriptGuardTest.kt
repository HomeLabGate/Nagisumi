// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranscriptGuardTest {
    private val en = setOf(Language.EN)

    @Test fun collapsesEnglishPhraseLoop() {
        val s = "this is a test to see if this works to see if this works " +
            "to see if this works"
        assertEquals("this is a test to see if this works", TranscriptGuard.clean(s, en))
    }

    @Test fun collapsesWordLoop() {
        val s = "let me see " + "what ".repeat(40) + "happens next"
        assertEquals("let me see what happens next", TranscriptGuard.clean(s, en))
    }

    @Test fun collapsesCharacterLoopAndPartialTail() {
        val s = "hello " + "vidvid".repeat(1) + "vid".repeat(30) + "vi"
        val out = TranscriptGuard.clean(s, en)
        assertTrue(out, out.length < 20)
    }

    @Test fun keepsLegitimateShortRepeats() {
        assertEquals("it is very very good", TranscriptGuard.clean("it is very very good", en))
        assertEquals("no no no way", TranscriptGuard.clean("no no no way", en))
        assertEquals("ha ha ha", TranscriptGuard.clean("ha ha ha", en))
    }

    @Test fun dropsStrayDiacriticWordsForEnglish() {
        val out = TranscriptGuard.clean("hello there Čero hamaš friend", en)
        assertEquals("hello there friend", out)
    }

    @Test fun dropsOtherScripts() {
        assertEquals("hello world", TranscriptGuard.clean("hello привет world", en))
    }

    @Test fun noLanguageSelectedKeepsAllScripts() {
        assertEquals("hello привет", TranscriptGuard.clean("hello привет", emptySet()))
    }

    @Test fun disabledLeavesTextUntouched() {
        val s = "what ".repeat(10)
        assertEquals(s, TranscriptGuard.clean(s, en, enabled = false))
    }

    @Test fun preservesLineBreaks() {
        assertEquals("one two\n\nthree", TranscriptGuard.clean("one two\n\nthree", en))
    }

    @Test fun inspectFlagsLoopsAndForeignScript() {
        val loop = TranscriptGuard.inspect("what " + "what ".repeat(20), en)
        assertTrue(loop.isSuspicious)
        assertTrue(loop.hadRepeatLoop)
        val foreign = TranscriptGuard.inspect("hello Čero", en)
        assertTrue(foreign.droppedForeignScript)
        assertTrue(foreign.isSuspicious)
        val clean = TranscriptGuard.inspect("it is very very good", en)
        assertTrue(!clean.isSuspicious)
        assertTrue(clean.damage < loop.damage)
    }
}
