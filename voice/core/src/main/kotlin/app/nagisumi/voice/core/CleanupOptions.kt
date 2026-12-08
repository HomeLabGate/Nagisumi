// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

/**
 * Extra rules for AI cleanup. They only apply when cleanup is on, and only
 * for languages listed in [languages].
 */
data class CleanupOptions(
    val languages: Set<Language> = setOf(Language.EN),
    val selfCorrection: Boolean = true,
    val spokenPunctuation: Boolean = true,
    val numberedLists: Boolean = true,
) {
    fun allows(language: Language): Boolean = language in languages

    fun withLanguage(language: Language, enabled: Boolean): CleanupOptions =
        copy(languages = if (enabled) languages + language else languages - language)

    fun encodeLanguages(): String =
        languages.map { it.code }.sorted().joinToString(",")

    companion object {
        fun decodeLanguages(raw: String?): Set<Language> =
            if (raw == null) {
                setOf(Language.EN)
            } else {
                raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    .mapNotNull { code ->
                        Language.entries.firstOrNull { it.code.equals(code, true) }
                    }
                    .toSet()
            }
    }
}
