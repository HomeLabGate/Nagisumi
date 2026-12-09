// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RewriteSpanTest {

    @Test
    fun `span is the text right before the cursor`() {
        val field = "Say hello world."
        val span = RewriteSpan.locate(field, field.length, field.length, " hello world.")
        assertEquals(RewriteSpan.Span(3, field.length), span)
    }

    @Test
    fun `span at the start of an empty field`() {
        val span = RewriteSpan.locate("hello", 5, 5, "hello")
        assertEquals(RewriteSpan.Span(0, 5), span)
    }

    @Test
    fun `moved cursor falls back to last occurrence before it`() {
        val field = "hello and hello again"
        // Cursor after " again"; the dictated "hello" is the second one.
        val span = RewriteSpan.locate(field, field.length, field.length, "hello")
        assertEquals(RewriteSpan.Span(10, 15), span)
    }

    @Test
    fun `edited away text is not found`() {
        assertNull(RewriteSpan.locate("Say goodbye", 11, 11, " hello"))
        assertNull(RewriteSpan.locate("", 0, 0, "hello"))
        assertNull(RewriteSpan.locate("hello", 5, 5, ""))
    }

    @Test
    fun `selection inside the span still locates it`() {
        val field = "Say hello world."
        val span = RewriteSpan.locate(field, 8, 8, " hello world.")
        assertEquals(RewriteSpan.Span(3, field.length), span)
    }

    @Test
    fun `prefix split keeps the smart-spacing space`() {
        assertEquals(" " to "hello world.", RewriteSpan.splitPrefix(" hello world."))
        assertEquals("" to "hello", RewriteSpan.splitPrefix("hello"))
    }
}
