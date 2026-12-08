// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

/** Builds the extra cleanup instructions and decides whether cleanup should run. */
object CleanupRules {

    fun shouldClean(
        options: CleanupOptions,
        text: String,
        language: Language = Language.EN,
    ): Boolean = text.isNotBlank() && options.allows(language)

    fun addendum(options: CleanupOptions, language: Language = Language.EN): String {
        val rules = buildList {
            if (options.selfCorrection) add(
                "Self-correction: when the speaker corrects themselves " +
                    "(\"scratch that\", \"actually\", \"I mean\", \"never mind\", " +
                    "\"no wait\"), keep only the corrected words and drop the " +
                    "retracted part and the correction phrase."
            )
            if (options.spokenPunctuation) add(
                "Spoken punctuation: turn spoken marks into symbols " +
                    "(\"comma\" -> \",\", \"period\" or \"full stop\" -> \".\", " +
                    "\"question mark\" -> \"?\", \"new line\" -> a line break, " +
                    "\"new paragraph\" -> a blank line, \"open parenthesis\" and " +
                    "\"close parenthesis\" -> ( and )). Only when they are clearly " +
                    "dictated as punctuation, not when they are part of a sentence."
            )
            if (options.numberedLists) add(
                "Lists: when the speaker dictates numbered items " +
                    "(\"number one ... number two ...\", \"first ... second ...\"), " +
                    "format them as a numbered list, one item per line."
            )
        }
        if (rules.isEmpty()) return ""
        return "\n\nAdditional rules:\n" + rules.joinToString("\n") { "- $it" }
    }
}
