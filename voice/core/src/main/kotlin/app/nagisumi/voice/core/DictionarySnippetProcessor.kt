// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

import kotlinx.serialization.Serializable

/** A spoken trigger phrase that expands to [expansion] in the final text. */
@Serializable
data class Snippet(
    val trigger: String,
    val expansion: String,
)

object DictionarySnippetProcessor {

    fun buildSttPrompt(dictionaryTerms: List<String>): String? {
        val cleaned = cleanTerms(dictionaryTerms)
        if (cleaned.isEmpty()) return null
        return cleaned.joinToString(", ")
    }

    fun buildLlmSystemPrompt(basePrompt: String, dictionaryTerms: List<String>): String {
        val cleaned = cleanTerms(dictionaryTerms)
        if (cleaned.isEmpty()) return basePrompt
        return buildString {
            append(basePrompt.trimEnd())
            append("\n\nCustom dictionary (use these exact spellings when relevant): ")
            append(cleaned.joinToString(", "))
        }
    }

    fun applySnippets(text: String, snippets: List<Snippet>): String {
        if (text.isEmpty() || snippets.isEmpty()) return text

        val validSnippets = snippets
            .map { Snippet(it.trigger.trim(), it.expansion) }
            .filter { it.trigger.isNotEmpty() }
            .sortedByDescending { it.trigger.length }

        if (validSnippets.isEmpty()) return text

        var result = text
        for (snippet in validSnippets) {
            val escaped = Regex.escape(snippet.trigger)
            val pattern = Regex(
                "(?<![\\p{L}\\p{N}])$escaped(?![\\p{L}\\p{N}])",
                RegexOption.IGNORE_CASE,
            )
            result = pattern.replace(result) { snippet.expansion }
        }
        return result
    }

    private fun cleanTerms(terms: List<String>): List<String> =
        terms.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
