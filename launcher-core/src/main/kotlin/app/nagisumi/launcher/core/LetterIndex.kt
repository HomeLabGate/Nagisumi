// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import java.text.Normalizer

/** Section letters for the drawer scrubber, mapped to the first grid index of each section. */
object LetterIndex {
    const val OTHER = '#'
    private val marks = Regex("\\p{M}+")

    /** Input must already be in display order; the result keeps that order of first appearance. */
    fun build(apps: List<AppEntry>): List<Pair<Char, Int>> {
        val result = LinkedHashMap<Char, Int>()
        apps.forEachIndexed { index, app -> result.putIfAbsent(letterOf(app.label), index) }
        return result.map { it.key to it.value }
    }

    fun letterOf(label: String): Char {
        // Strip accents so "Édition" files under E like the A-Z ordering does.
        val first = Normalizer.normalize(label.trim(), Normalizer.Form.NFD)
            .replace(marks, "")
            .firstOrNull()
            ?.uppercaseChar()
        return when {
            first == null -> OTHER
            first in 'A'..'Z' -> first
            first == 'ي' || first == 'ى' -> 'ی'
            first == 'ك' -> 'ک'
            first.isLetter() && Character.UnicodeScript.of(first.code) ==
                Character.UnicodeScript.ARABIC -> first
            else -> OTHER
        }
    }
}
