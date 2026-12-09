// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import org.junit.Assert.assertEquals
import org.junit.Test

class TextInsertionTest {

    @Test
    fun `no space at the start of a field`() {
        assertEquals("Hello", TextInsertion.withSmartSpacing(null, "Hello"))
        assertEquals("Hello", TextInsertion.withSmartSpacing("", "Hello"))
    }

    @Test
    fun `one space after a word`() {
        assertEquals(" world", TextInsertion.withSmartSpacing("Hello", "world"))
        assertEquals(" world", TextInsertion.withSmartSpacing("Hello.", "world"))
    }

    @Test
    fun `no extra space after whitespace or an opening bracket`() {
        assertEquals("world", TextInsertion.withSmartSpacing("Hello ", "world"))
        assertEquals("world", TextInsertion.withSmartSpacing("Hello\n", "world"))
        assertEquals("world", TextInsertion.withSmartSpacing("Hello (", "world"))
        assertEquals("world", TextInsertion.withSmartSpacing("Hello \"", "world"))
    }

    @Test
    fun `no space before punctuation`() {
        assertEquals(".", TextInsertion.withSmartSpacing("Hello", "."))
        assertEquals(", and", TextInsertion.withSmartSpacing("Hello", ", and"))
        assertEquals("!", TextInsertion.withSmartSpacing("Hello", "!"))
    }

    @Test
    fun `leading whitespace in the insertion is dropped`() {
        assertEquals("world", TextInsertion.withSmartSpacing("Hello ", "  world"))
        assertEquals(" world", TextInsertion.withSmartSpacing("Hello", "  world"))
    }

    @Test
    fun `blank insertion stays blank`() {
        assertEquals("", TextInsertion.withSmartSpacing("Hello", ""))
        assertEquals("", TextInsertion.withSmartSpacing("Hello", "   "))
    }
}
