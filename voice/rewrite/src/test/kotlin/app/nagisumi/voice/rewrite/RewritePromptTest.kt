// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite

import app.nagisumi.voice.rewrite.llm.RewritePrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewritePromptTest {
    @Test
    fun `prompt carries system rule style line and text`() {
        val prompt = RewritePrompt.build("  hello their  ", RewriteStyle.FIX)
        assertTrue(prompt.startsWith("<|im_start|>system\n"))
        assertTrue(prompt.contains(RewritePrompt.SYSTEM))
        assertTrue(prompt.contains("Fix spelling, grammar and punctuation only."))
        assertTrue(prompt.contains("<|im_start|>user\nhello their<|im_end|>"))
        assertTrue(prompt.endsWith("<|im_start|>assistant\n<think>\n\n</think>\n\n"))
    }

    @Test
    fun `every style has a distinct line`() {
        val lines = RewriteStyle.entries.map { RewritePrompt.styleLine(it, "make it a poem") }
        assertEquals(lines.size, lines.toSet().size)
    }

    @Test
    fun `custom style uses the user instruction`() {
        assertEquals(
            "make it a poem",
            RewritePrompt.styleLine(RewriteStyle.CUSTOM, "  make it a poem  "),
        )
        assertEquals(
            "Rewrite it clearly.",
            RewritePrompt.styleLine(RewriteStyle.CUSTOM, null),
        )
    }

    @Test
    fun `clean strips template leftovers and quotes`() {
        assertEquals("Hello there.", RewritePrompt.clean("\"Hello there.\"<|im_end|>"))
        assertEquals(
            "Done.",
            RewritePrompt.clean("<think>hmm</think>\nDone.<|endoftext|>"),
        )
    }
}
