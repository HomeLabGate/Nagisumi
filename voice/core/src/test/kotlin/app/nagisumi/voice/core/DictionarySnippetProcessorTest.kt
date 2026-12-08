// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionarySnippetProcessorTest {

    @Test
    fun buildSttPromptTrimsDeduplicatesAndReturnsNullWhenEmpty() {
        assertNull(DictionarySnippetProcessor.buildSttPrompt(emptyList()))
        assertNull(DictionarySnippetProcessor.buildSttPrompt(listOf("  ", "")))
        assertEquals(
            "Speaches, Tailscale, Ollama",
            DictionarySnippetProcessor.buildSttPrompt(
                listOf(" Speaches ", "Tailscale", "Speaches", "Ollama")
            ),
        )
    }

    @Test
    fun buildLlmSystemPromptAppendsCustomDictionaryWhenPresent() {
        val base = "Clean up the transcript."
        assertEquals(base, DictionarySnippetProcessor.buildLlmSystemPrompt(base, emptyList()))

        val withDict = DictionarySnippetProcessor.buildLlmSystemPrompt(
            base,
            listOf("Handy", "Nagisumi"),
        )
        assertTrue(withDict.startsWith(base))
        assertTrue(withDict.contains("Handy, Nagisumi"))
    }

    @Test
    fun applySnippetsExpandsCaseInsensitivelyWithWordBoundaries() {
        val snippets = listOf(
            Snippet("my email", "user@example.test"),
            Snippet("sig", "Best regards,\nAlex"),
        )
        val input = "Send it to My Email and check signal before sig."
        val output = DictionarySnippetProcessor.applySnippets(input, snippets)

        assertEquals(
            "Send it to user@example.test and check signal before Best regards,\nAlex.",
            output,
        )
    }

    @Test
    fun applySnippetsMatchesLongestTriggerFirst() {
        val snippets = listOf(
            Snippet("my address", "1 Example Street"),
            Snippet("my full address", "1 Example Street, Example Town"),
        )
        val output = DictionarySnippetProcessor.applySnippets(
            "Send it to my full address please.",
            snippets,
        )
        assertEquals("Send it to 1 Example Street, Example Town please.", output)
    }
}
