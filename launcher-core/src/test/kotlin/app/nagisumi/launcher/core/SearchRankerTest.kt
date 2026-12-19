// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRankerTest {
    @Test
    fun emptyAndBlankQueriesReturnNoApps() {
        val apps = listOf(app("Maps", "com.example.maps"))

        assertTrue(SearchRanker.rank("", apps).isEmpty())
        assertTrue(SearchRanker.rank("   ", apps).isEmpty())
    }

    @Test
    fun exactMatchOutranksPrefix() {
        val apps = listOf(
            app("Maps Go", "com.example.go"),
            app("Maps", "com.example.maps"),
        )

        assertEquals(listOf("Maps", "Maps Go"), labels(SearchRanker.rank("maps", apps)))
    }

    @Test
    fun prefixOutranksLaterWordStart() {
        val apps = listOf(
            app("Google Maps", "com.example.google"),
            app("Maps", "com.example.maps"),
        )

        assertEquals(listOf("Maps", "Google Maps"), labels(SearchRanker.rank("map", apps)))
    }

    @Test
    fun wordStartOutranksContains() {
        val apps = listOf(
            app("Remap", "com.example.remap"),
            app("Google Maps", "com.example.google"),
        )

        assertEquals(listOf("Google Maps", "Remap"), labels(SearchRanker.rank("map", apps)))
    }

    @Test
    fun containsOutranksSubsequence() {
        val apps = listOf(
            app("Mobile App", "com.example.mobile"),
            app("Remap", "com.example.remap"),
        )

        assertEquals(listOf("Remap", "Mobile App"), labels(SearchRanker.rank("map", apps)))
    }

    @Test
    fun initialsMatchAcrossWords() {
        val apps = listOf(
            app("Calculator", "com.example.calculator"),
            app("Google Maps", "com.example.google"),
        )

        assertEquals(listOf("Google Maps"), labels(SearchRanker.rank("gm", apps)))
    }

    @Test
    fun initialsOutrankSingleWordFuzzyMatches() {
        val apps = listOf(
            app("Gemini", "com.example.gemini"),
            app("Google Maps", "com.example.google"),
        )

        assertEquals(listOf("Google Maps", "Gemini"), labels(SearchRanker.rank("gm", apps)))
    }

    @Test
    fun matchingIgnoresCaseAndAccents() {
        val apps = listOf(
            app("Caffeine", "com.example.caffeine"),
            app("Café", "com.example.cafe"),
        )

        assertEquals(listOf("Café", "Caffeine"), labels(SearchRanker.rank("CAFE", apps)))
    }

    @Test
    fun matchingTrimsQueryAndLabels() {
        val apps = listOf(app("  Maps  ", "com.example.maps"))

        assertEquals(listOf("Maps"), SearchRanker.rank("  maps  ", apps).map { it.label.trim() })
    }

    @Test
    fun subsequenceMatchesCharactersInOrder() {
        val apps = listOf(
            app("Calculator", "com.example.calculator"),
            app("Google Maps", "com.example.google"),
        )

        assertEquals(listOf("Google Maps"), labels(SearchRanker.rank("gmaps", apps)))
    }

    @Test
    fun equalScoresUsePackageNameTieBreaker() {
        val apps = listOf(
            app("Alpha", "com.zeta"),
            app("Alpha", "com.alpha"),
        )

        val ranked = SearchRanker.rank("alpha", apps)

        assertEquals(listOf("com.alpha", "com.zeta"), ranked.map { it.packageName })
    }

    @Test
    fun nonMatchingAppsAreExcluded() {
        val apps = listOf(app("Calculator", "com.example.calculator"))

        assertTrue(SearchRanker.rank("zzz", apps).isEmpty())
    }

    @Test
    fun roleKeywordRanksResolvedDefaultFirst() {
        val apps = listOf(
            app("Files", "com.example.files"),
            app("Documents", "app.nagisumi.files"),
        )
        val ranked = SearchRanker.rank(
            "files",
            apps,
            mapOf(AppRole.FILES to "app.nagisumi.files"),
        )
        assertEquals(
            listOf("app.nagisumi.files", "com.example.files"),
            ranked.map { it.packageName },
        )
    }

    @Test
    fun roleKeywordIncludesDefaultWhoseLabelDoesNotMatch() {
        val apps = listOf(app("Documents", "com.example.documentsui"))
        val ranked = SearchRanker.rank(
            "files",
            apps,
            mapOf(AppRole.FILES to "com.example.documentsui"),
        )
        assertEquals(listOf("Documents"), labels(ranked))
    }

    @Test
    fun nonKeywordQueryDoesNotBoostRoleDefault() {
        val apps = listOf(
            app("Music", "com.example.music"),
            app("Tunes", "app.nagisumi.music"),
        )
        val ranked = SearchRanker.rank(
            "mus",
            apps,
            mapOf(AppRole.MUSIC to "app.nagisumi.music"),
        )
        assertEquals(listOf("Music"), labels(ranked))
    }

    @Test
    fun sentencePunctuationDoesNotHideExactApp() {
        val apps = listOf(app("Maps", "com.example.maps"), app("Maps Go", "com.example.go"))

        for (query in listOf("Maps.", "Maps…", "“Maps.”", "Maps。")) {
            assertEquals(query, listOf("Maps", "Maps Go"), labels(SearchRanker.rank(query, apps)))
        }
    }

    @Test
    fun rtlPunctuationAndBidiFormattingDoNotHideExactApp() {
        val apps = listOf(app("نقشه", "com.example.maps"), app("تقویم", "com.example.calendar"))

        val result = SearchRanker.rank("\u2067نقشه؟\u2069", apps)

        assertEquals(listOf("نقشه"), labels(result))
    }

    @Test
    fun punctuationSeparatesWordsInLabelsAndQueries() {
        val apps = listOf(app("Google-Maps", "com.example.maps"))

        assertEquals(listOf("Google-Maps"), labels(SearchRanker.rank("Google, Maps.", apps)))
        assertTrue(SearchRanker.rank("… ؟.", apps).isEmpty())
    }

    @Test
    fun punctuationDoesNotDisableRoleShortcut() {
        val apps = listOf(app("Documents", "com.example.documentsui"))

        val result = SearchRanker.rank(
            "files.",
            apps,
            mapOf(AppRole.FILES to "com.example.documentsui"),
        )

        assertEquals(listOf("Documents"), labels(result))
    }

    @Test
    fun simpleHomeSearchUsesRenamesAndKeepsMixedLanguageProfileMatchesDistinct() {
        val personal = app("Notes", "com.example.notes")
        val work = app("Notes", "com.example.notes", userId = 10)
        val hidden = app("Pocket دفتر", "com.example.hidden")
        val title = "Pocket دفتر"
        val visible = AppOrdering.visible(
            listOf(work, personal, hidden),
            hidden = setOf(hidden.key),
            renamed = mapOf(personal.key to title, work.key to title),
            locale = java.util.Locale.US,
        )

        val ranked = SearchRanker.rank("pocket دفتر.", visible)
        assertEquals(setOf(personal.key, work.key), ranked.map { it.key }.toSet())
        assertEquals(listOf(title, title), labels(ranked))
        assertTrue(SearchRanker.rank("no match", visible).isEmpty())
    }

    @Test
    fun terminalQueryFindsTermuxUnderItsNagisumiName() {
        val apps = listOf(
            app("Termux", "com.termux"),
            app("Maps", "com.example.maps"),
        )

        val ranked = SearchRanker.rank("terminal", apps)
        assertEquals(listOf("Terminal"), labels(ranked))
        assertEquals("com.termux", ranked.single().packageName)
    }

    @Test
    fun termuxQueryStillFindsTermuxUnderItsOwnName() {
        val apps = listOf(app("Termux", "com.termux"))

        assertEquals(listOf("Termux"), labels(SearchRanker.rank("termux", apps)))
        assertEquals(listOf("Terminal"), labels(SearchRanker.rank("term", apps)))
    }

    @Test
    fun terminalAliasDoesNotApplyToWorkProfileOrOtherPackages() {
        val apps = listOf(
            app("Termux", "com.termux", userId = 10),
            app("Termux API", "com.termux.api"),
        )

        assertTrue(SearchRanker.rank("terminal", apps).isEmpty())
    }

    private fun labels(apps: List<AppEntry>): List<String> = apps.map { it.label }

    private fun app(
        label: String,
        packageName: String,
        activityName: String = "$packageName.MainActivity",
        userId: Long = 0,
    ): AppEntry = AppEntry(
        key = AppKey(packageName, activityName, userId),
        label = label,
        packageName = packageName,
        activityName = activityName,
        userId = userId,
        isWorkProfile = userId != 0L,
    )
}
