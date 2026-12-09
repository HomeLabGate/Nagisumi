// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

/**
 * Smart spacing for dictated text (the pure piece of Dewtype's
 * TextInsertionLogic): a committed chunk gets one leading space when the
 * text before the cursor needs one, and none at the start of a field,
 * after whitespace or an opening bracket/quote, or before punctuation.
 */
object TextInsertion {

    private val noSpaceAfter = setOf('(', '[', '{', '<', '"', '“', '‘', '/', '-')
    private val noSpaceBefore = setOf(
        '.', ',', '!', '?', ';', ':', '%', ')', ']', '}', '>', '”', '’', '\'',
    )

    /**
     * [insertion] ready to commit after [beforeCursor] (the text already in
     * the field before the cursor, or null when it cannot be read).
     * Blank insertions stay blank.
     */
    fun withSmartSpacing(beforeCursor: String?, insertion: String): String {
        val text = insertion.trimStart()
        if (text.isEmpty()) return ""
        val before = beforeCursor.orEmpty()
        if (before.isEmpty()) return text
        val last = before.last()
        if (last.isWhitespace() || last in noSpaceAfter) return text
        if (text.first() in noSpaceBefore) return text
        return " $text"
    }
}
