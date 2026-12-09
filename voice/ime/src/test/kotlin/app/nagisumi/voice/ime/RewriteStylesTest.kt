// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RewriteStylesTest {
    @Test
    fun codecRoundTripsTabsNewlinesAndBackslashes() {
        val styles = listOf(
            CustomRewriteStyle("Poem", "Make it rhyme.\nKeep it short."),
            CustomRewriteStyle("Tab\tname", "Use a \\ backslash"),
        )
        assertEquals(styles, CustomRewriteStyleCodec.decode(
            CustomRewriteStyleCodec.encode(styles),
        ))
    }

    @Test
    fun decodeDropsBlankAndMalformedLines() {
        val decoded = CustomRewriteStyleCodec.decode(
            "\nno separator\nGood\tDo it well\n\t\nName only\t\n",
        )
        assertEquals(listOf(CustomRewriteStyle("Good", "Do it well")), decoded)
    }

    @Test
    fun normalizeCapsAtSixAndTrims() {
        val styles = (1..9).map { CustomRewriteStyle(" Style $it ", " Do $it ") }
        val normalized = CustomRewriteStyles.normalize(styles)
        assertEquals(CustomRewriteStyle.MAX_STYLES, normalized.size)
        assertEquals(CustomRewriteStyle("Style 1", "Do 1"), normalized.first())
    }

    @Test
    fun sanitizedRejectsBlankFields() {
        assertNull(CustomRewriteStyle(" ", "instruction").sanitized())
        assertNull(CustomRewriteStyle("name", " ").sanitized())
    }

    @Test
    fun moveReordersAndClamps() {
        val styles = listOf("a", "b", "c").map { CustomRewriteStyle(it, "do $it") }
        assertEquals(
            listOf("b", "a", "c"),
            CustomRewriteStyles.move(styles, 0, 1).map { it.name },
        )
        assertEquals(styles, CustomRewriteStyles.move(styles, 0, -1))
        assertEquals(styles, CustomRewriteStyles.move(styles, 9, 1))
        assertEquals(
            listOf("b", "c", "a"),
            CustomRewriteStyles.move(styles, 0, 5).map { it.name },
        )
    }
}
