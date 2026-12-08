// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionEventsTest {

    @Test
    fun emptyArray_parsesToNoEvents() {
        assertEquals(emptyList<TinyEvent>(), SessionEvents.parse("[]"))
        assertEquals(emptyList<TinyEvent>(), SessionEvents.parse("not json"))
    }

    @Test
    fun commit_withJoinWords() {
        val events = SessionEvents.parse(
            """[{"type":"commit","words":[
                {"text":"Hello","start":0.52,"end":0.9},
                {"text":",","start":0.9,"end":0.95,"join":true},
                {"text":"world","start":1.0,"end":1.4}]}]""",
        )
        assertEquals(1, events.size)
        val commit = events.single() as TinyEvent.Commit
        assertEquals("Hello, world", AsrText.join(commit.words))
        assertEquals(0.52, commit.words[0].start, 0.001)
        assertTrue(commit.words[1].join)
    }

    @Test
    fun partialThenCommit() {
        val events = SessionEvents.parse(
            """[{"type":"partial","open":[{"text":"hel","start":0.1,"end":0.3}],
                "tail":[{"text":"...","start":0.3,"end":0.4,"join":true}]},
               {"type":"commit","words":[{"text":"hello","start":0.1,"end":0.5}]}]""",
        )
        assertEquals(2, events.size)
        val partial = events[0] as TinyEvent.Partial
        assertEquals("hel...", AsrText.join(partial.open + partial.tail))
        assertTrue(events[1] is TinyEvent.Commit)
    }

    @Test
    fun eouLanguageAndReplace() {
        val events = SessionEvents.parse(
            """[{"type":"language","lang":"en"},
               {"type":"eou","at":3.1,"p":0.93},
               {"type":"replace","words":[{"text":"Done.","start":0.0,"end":1.0}]},
               {"type":"something-new","words":[]}]""",
        )
        assertEquals(
            listOf(
                TinyEvent.Language("en"),
                TinyEvent.Eou(3.1, 0.93f),
                TinyEvent.Replace(listOf(AsrWord("Done.", 0.0, 1.0))),
            ),
            events,
        )
    }
}
