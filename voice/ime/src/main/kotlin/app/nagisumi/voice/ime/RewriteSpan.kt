// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

/**
 * Locating the just-dictated span inside the field text, for the rewrite
 * chips (task 087). Pure logic over the extracted text so it unit-tests
 * without an InputConnection.
 */
object RewriteSpan {

    /** A half-open [start, end) range in the field text. */
    data class Span(val start: Int, val end: Int)

    /**
     * Where [committed] (the exact text dictation inserted, smart-spacing
     * prefix included) sits in [fieldText], given the cursor/selection
     * [selectionStart]..[selectionEnd] from the extracted text.
     *
     * The normal case is the cursor right after the inserted text. If the
     * cursor moved, fall back to the last occurrence that ends at or before
     * the selection start. Null when the text is gone (edited away), in
     * which case the chips must not touch the field.
     */
    fun locate(
        fieldText: String,
        selectionStart: Int,
        selectionEnd: Int,
        committed: String,
    ): Span? {
        if (committed.isEmpty() || committed.length > fieldText.length) return null
        val cursor = selectionEnd.coerceIn(0, fieldText.length)
        val atCursor = cursor - committed.length
        if (atCursor >= 0 &&
            fieldText.regionMatches(atCursor, committed, 0, committed.length)
        ) {
            return Span(atCursor, cursor)
        }
        val limit = selectionStart.coerceIn(0, fieldText.length)
        val found = fieldText.lastIndexOf(committed, limit)
        return if (found >= 0) Span(found, found + committed.length) else null
    }

    /**
     * Splits the smart-spacing prefix dictation may have inserted (leading
     * whitespace) from the words themselves, so a rewrite keeps the prefix
     * and only the words change.
     */
    fun splitPrefix(committed: String): Pair<String, String> {
        val core = committed.trimStart()
        return committed.dropLast(core.length) to core
    }
}
