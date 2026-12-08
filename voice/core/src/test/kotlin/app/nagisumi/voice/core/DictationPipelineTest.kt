// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DictationPipelineTest {

    @Test fun guardStyleAndSnippetsRunWithoutCleanup() {
        val pipeline = DictationPipeline()
        val result = pipeline.process(
            "hello hello hello hello there sig",
            PipelineConfig(
                style = WritingStyle.FORMAL,
                snippets = listOf(Snippet("sig", "Best regards")),
            ),
        )
        val success = result as PipelineResult.Success
        assertEquals("Hello there Best regards.", success.finalText)
        assertEquals("hello there sig", success.rawText)
    }

    @Test fun blankTranscriptIsNoSpeech() {
        assertEquals(PipelineResult.NoSpeech, DictationPipeline().process("   "))
    }

    @Test fun cleanupReceivesPromptWithRulesAndDictionary() {
        var seenPrompt = ""
        val pipeline = DictationPipeline { text, prompt ->
            seenPrompt = prompt
            CleanupOutcome(text.replace("um ", ""))
        }
        val result = pipeline.process(
            "um hello Nagisumi",
            PipelineConfig(
                cleanupEnabled = true,
                baseCleanupPrompt = "Clean up the transcript.",
                dictionaryTerms = listOf("Nagisumi"),
            ),
        )
        val success = result as PipelineResult.Success
        assertEquals("hello Nagisumi", success.finalText)
        assertTrue(seenPrompt.contains("scratch that"))
        assertTrue(seenPrompt.contains("Custom dictionary"))
        assertTrue(seenPrompt.contains("Nagisumi"))
    }

    @Test fun cleanupSkippedWhenDisabled() {
        var called = false
        val pipeline = DictationPipeline { text, _ ->
            called = true
            CleanupOutcome(text)
        }
        pipeline.process("hello", PipelineConfig(cleanupEnabled = false))
        assertEquals(false, called)
    }
}
