// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite

import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.rewrite.rules.RuleRewriteEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleRewriteEngineTest {

    private val engine = RuleRewriteEngine()

    private fun ok(outcome: Outcome<String>): String =
        (outcome as Outcome.Ok).value

    @Test
    fun `supports fix and list only`() {
        assertEquals(
            setOf(RewriteStyle.FIX, RewriteStyle.LIST),
            engine.supports,
        )
    }

    @Test
    fun `fix capitalises and adds final punctuation`() = runTest {
        assertEquals(
            "Hello there, this is a test.",
            ok(engine.rewrite("hello there, this is a test", RewriteStyle.FIX)),
        )
    }

    @Test
    fun `fix capitalises every sentence and keeps question marks`() = runTest {
        assertEquals(
            "Are you coming? I will wait here. Bring the keys!",
            ok(
                engine.rewrite(
                    "are you coming? i will wait here. bring the keys!",
                    RewriteStyle.FIX,
                ),
            ),
        )
    }

    @Test
    fun `fix removes doubled words`() = runTest {
        assertEquals(
            "I went to the shop.",
            ok(engine.rewrite("i went to the the shop", RewriteStyle.FIX)),
        )
    }

    @Test
    fun `fix keeps punctuation from the doubled copy`() = runTest {
        assertEquals(
            "That is the end.",
            ok(engine.rewrite("that is the end end.", RewriteStyle.FIX)),
        )
    }

    @Test
    fun `fix normalises whitespace and punctuation spacing`() = runTest {
        assertEquals(
            "Wait, what happened?",
            ok(engine.rewrite("  wait ,   what   happened ? ", RewriteStyle.FIX)),
        )
    }

    @Test
    fun `fix leaves correct text unchanged`() = runTest {
        val text = "The meeting moved to 3.5 hours from now. See you then."
        assertEquals(text, ok(engine.rewrite(text, RewriteStyle.FIX)))
    }

    @Test
    fun `list splits sentences into bullets`() = runTest {
        assertEquals(
            "- Buy milk\n- Call the bank\n- Water the plants",
            ok(
                engine.rewrite(
                    "buy milk. call the bank. water the plants.",
                    RewriteStyle.LIST,
                ),
            ),
        )
    }

    @Test
    fun `list keeps questions and handles lines`() = runTest {
        assertEquals(
            "- Are we ready?\n- Almost there",
            ok(engine.rewrite("are we ready?\nalmost there", RewriteStyle.LIST)),
        )
    }

    @Test
    fun `list of one sentence is one bullet`() = runTest {
        assertEquals(
            "- Just this",
            ok(engine.rewrite("just this.", RewriteStyle.LIST)),
        )
    }

    @Test
    fun `unsupported style is an error`() = runTest {
        val outcome = engine.rewrite("make this shorter please", RewriteStyle.SHORTER)
        assertTrue(outcome is Outcome.Err)
    }

    @Test
    fun `blank text is an error`() = runTest {
        assertTrue(engine.rewrite("   ", RewriteStyle.FIX) is Outcome.Err)
        assertTrue(engine.rewrite("", RewriteStyle.LIST) is Outcome.Err)
    }
}
