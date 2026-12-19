// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import java.text.Normalizer
import java.util.Locale

/** Ranks the best match kind for each app, then applies normal launcher ordering. */
object SearchRanker {
    private val diacritics = Regex("\\p{M}+")
    private val wordSeparator = Regex("[^\\p{L}\\p{N}]+")

    private val punctuationAndSpaces = Regex("[\\p{P}\\p{Z}\\s]+")
    private val bidiFormatting = Regex("[\\u061C\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]")

    /**
     * [roleDefaults] maps each role to its resolved package. An exact role
     * keyword query ("files", "music", ...) ranks that role's default app
     * first, even when its label does not contain the keyword.
     */
    fun rank(
        query: String,
        apps: List<AppEntry>,
        roleDefaults: Map<AppRole, String> = emptyMap(),
    ): List<AppEntry> {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return emptyList()
        val roleDefault = AppRole.entries
            .firstOrNull { it.key == normalizedQuery }
            ?.let { roleDefaults[it] }

        val tieOrdering = AppOrdering.comparator(Locale.getDefault())
        return apps.mapNotNull { app ->
            if (!app.isWorkProfile && app.packageName == roleDefault) {
                return@mapNotNull RankedApp(app, ROLE_DEFAULT)
            }
            val labelScore = score(normalizedQuery, normalize(app.label))
            // Companion apps answer to their Nagisumi name as well as their
            // own: "terminal" finds Termux, shown as Terminal. The better
            // match wins, so "termux" still finds it under its own name.
            val alias = if (app.isWorkProfile) null else SEARCH_ALIASES[app.packageName]
            val aliasScore = alias?.let { score(normalizedQuery, normalize(it)) } ?: NO_MATCH
            when {
                alias != null && aliasScore > NO_MATCH && aliasScore >= labelScore ->
                    RankedApp(app.copy(label = alias), aliasScore)
                labelScore == NO_MATCH -> null
                else -> RankedApp(app, labelScore)
            }
        }.sortedWith(
            compareByDescending<RankedApp> { it.score }
                .thenComparator { left, right -> tieOrdering.compare(left.app, right.app) },
        ).map { it.app }
    }

    private fun score(query: String, label: String): Int {
        if (query == label) return EXACT
        if (label.startsWith(query)) return PREFIX

        val words = label.split(wordSeparator).filter { it.isNotEmpty() }
        val initials = words.mapNotNull { it.firstOrNull() }.joinToString("")
        if (words.any { it.startsWith(query) } || initials.startsWith(query)) {
            return WORD_START
        }
        if (label.contains(query)) return CONTAINS
        if (isSubsequence(query, label)) return SUBSEQUENCE
        return NO_MATCH
    }

    private fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        val plain = bidiFormatting.replace(diacritics.replace(decomposed, ""), "")
        // Dictation may insert sentence punctuation. Match labels using the same
        // separators, without changing what is displayed or handed to web search.
        return punctuationAndSpaces.replace(plain, " ").trim().lowercase(Locale.ROOT)
    }

    private fun isSubsequence(query: String, label: String): Boolean {
        var queryIndex = 0
        var labelIndex = 0
        while (queryIndex < query.length && labelIndex < label.length) {
            if (query[queryIndex] == label[labelIndex]) queryIndex++
            labelIndex++
        }
        return queryIndex == query.length
    }

    /** Nagisumi names companion packages also answer to in search. */
    private val SEARCH_ALIASES = mapOf(
        SuiteApps.TERMINAL_PACKAGE to SuiteApps.TERMINAL_LABEL,
    )

    private data class RankedApp(val app: AppEntry, val score: Int)

    private const val NO_MATCH = 0
    private const val SUBSEQUENCE = 1
    private const val CONTAINS = 2
    private const val WORD_START = 3
    private const val PREFIX = 4
    private const val EXACT = 5
    private const val ROLE_DEFAULT = 6
}
