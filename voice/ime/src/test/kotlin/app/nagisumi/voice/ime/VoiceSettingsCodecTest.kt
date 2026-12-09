// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import app.nagisumi.voice.core.Snippet
import app.nagisumi.voice.models.ModelPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VoiceSettingsCodecTest {

    @Test
    fun `defaults are tap, auto-stop, provisional pack, history off`() {
        val settings = VoiceSettings()
        assertFalse(settings.holdToTalk)
        assertEquals(ModelPacks.DEFAULT_ENGLISH_PACK, settings.packId)
        assertFalse(settings.localHistory)
    }

    @Test
    fun `dictionary terms round-trip, blanks and duplicates dropped`() {
        val terms = VoiceSettingsCodec.parseTerms("Nagisumi\n\n  tinyasr \nNagisumi\n")
        assertEquals(listOf("Nagisumi", "tinyasr"), terms)
        assertEquals(terms, VoiceSettingsCodec.parseTerms(VoiceSettingsCodec.formatTerms(terms)))
    }

    @Test
    fun `snippets round-trip and malformed lines are skipped`() {
        val snippets = VoiceSettingsCodec.parseSnippets(
            "my email = me@example.com\nno separator\n = orphan\nsig = Best, P",
        )
        assertEquals(
            listOf(Snippet("my email", "me@example.com"), Snippet("sig", "Best, P")),
            snippets,
        )
        assertEquals(
            snippets,
            VoiceSettingsCodec.parseSnippets(VoiceSettingsCodec.formatSnippets(snippets)),
        )
    }
}
