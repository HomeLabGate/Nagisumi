// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

/**
 * Dictation languages. English only for now; more languages are added here
 * (with their text handling) in later tasks.
 */
enum class Language(val code: String, val label: String) {
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): Language =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}
