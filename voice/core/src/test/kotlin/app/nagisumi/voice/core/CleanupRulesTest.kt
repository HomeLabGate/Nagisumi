// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CleanupRulesTest {
    @Test fun defaultsAreEnglishOnly() {
        val options = CleanupOptions()
        assertTrue(options.allows(Language.EN))
        assertEquals(setOf(Language.EN), options.languages)
    }

    @Test fun englishTextIsCleanedByDefault() {
        assertTrue(CleanupRules.shouldClean(CleanupOptions(), "hello"))
        assertFalse(CleanupRules.shouldClean(CleanupOptions(), "   "))
        val disabled = CleanupOptions().withLanguage(Language.EN, false)
        assertFalse(CleanupRules.shouldClean(disabled, "hello"))
    }

    @Test fun englishAddendumContainsEnabledRulesOnly() {
        val all = CleanupRules.addendum(CleanupOptions())
        assertTrue(all.contains("scratch that"))
        assertTrue(all.contains("new line"))
        assertTrue(all.contains("numbered list"))
        val onlyLists = CleanupRules.addendum(
            CleanupOptions(selfCorrection = false, spokenPunctuation = false)
        )
        assertFalse(onlyLists.contains("scratch that"))
        assertTrue(onlyLists.contains("numbered list"))
        assertEquals(
            "",
            CleanupRules.addendum(
                CleanupOptions(setOf(Language.EN), false, false, false)
            ),
        )
    }

    @Test fun languageEncodingRoundTrips() {
        assertEquals("en", CleanupOptions().encodeLanguages())
        assertEquals(setOf(Language.EN), CleanupOptions.decodeLanguages("en"))
        assertEquals(setOf(Language.EN), CleanupOptions.decodeLanguages(null))
        assertEquals(emptySet<Language>(), CleanupOptions.decodeLanguages(""))
    }
}
