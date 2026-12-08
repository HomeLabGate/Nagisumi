// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WritingStylesTest {
    private fun f(t: String, s: WritingStyle) = StyleFormatter.apply(t, s)

    @Test fun asSpokenNeverChangesText() =
        assertEquals("hey, what's up", f("hey, what's up", WritingStyle.AS_SPOKEN))

    @Test fun formalCapitalisesAndEndsWithPeriod() {
        assertEquals("Hello there.", f("hello there", WritingStyle.FORMAL))
        assertEquals("Are you coming?", f("are you coming?", WritingStyle.FORMAL))
    }

    @Test fun casualDropsFinalPeriodButKeepsQuestions() {
        assertEquals("Sounds good", f("sounds good.", WritingStyle.CASUAL))
        assertEquals("Sounds good?", f("sounds good?", WritingStyle.CASUAL))
        assertEquals("Wait...", f("wait...", WritingStyle.CASUAL))
    }

    @Test fun veryCasualLowercasesAndRemovesCommas() {
        assertEquals("hey are you free", f("Hey, are you free.", WritingStyle.VERY_CASUAL))
        assertEquals("I'm there soon", f("I'm there, soon.", WritingStyle.VERY_CASUAL))
        assertEquals("NASA called", f("NASA called", WritingStyle.VERY_CASUAL))
    }

    @Test fun excitedEndsWithExclamation() {
        assertEquals("Great news!", f("great news.", WritingStyle.EXCITED))
        assertEquals("Great news!", f("great news", WritingStyle.EXCITED))
        assertEquals("Really?!", f("Really?!", WritingStyle.EXCITED))
    }

    @Test fun emptyAndBlankAreUntouched() {
        assertEquals("", f("", WritingStyle.FORMAL))
        assertEquals("   ", f("   ", WritingStyle.FORMAL))
    }

    @Test fun everyStyleHasAnEnglishExample() {
        WritingStyle.entries.forEach {
            assertTrue(StyleExamples.english(it).isNotBlank())
        }
        assertEquals(
            StyleExamples.english(WritingStyle.VERY_CASUAL),
            StyleExamples.english(WritingStyle.VERY_CASUAL).lowercase(),
        )
        assertTrue(StyleExamples.english(WritingStyle.EXCITED).endsWith("!"))
    }

    @Test fun categoriesFromKnownAndCustomApps() {
        var s = StyleSettings()
        assertEquals(AppCategory.EMAIL, s.categoryFor("com.google.android.gm"))
        assertEquals(AppCategory.PERSONAL, s.categoryFor("org.telegram.messenger"))
        assertEquals(AppCategory.OTHER, s.categoryFor("com.unknown.app"))
        assertEquals(AppCategory.OTHER, s.categoryFor(null))
        s = s.withApp("com.unknown.app", AppCategory.WORK)
            .withApp("com.google.android.gm", AppCategory.PERSONAL)
        assertEquals(AppCategory.WORK, s.categoryFor("com.unknown.app"))
        assertEquals(AppCategory.PERSONAL, s.categoryFor("com.google.android.gm"))
        assertEquals(listOf("com.unknown.app"), s.customAppsIn(AppCategory.WORK))
        assertEquals(
            AppCategory.OTHER,
            s.withoutApp("com.unknown.app").categoryFor("com.unknown.app"),
        )
    }

    @Test fun invalidPackageNamesAreRejected() {
        val s = StyleSettings().withApp("not a package", AppCategory.WORK)
            .withApp("", AppCategory.WORK)
        assertTrue(s.customApps.isEmpty())
        assertTrue(KnownApps.isValidPackage("com.example.app_1"))
    }

    @Test fun defaultsAreAsSpoken() {
        assertEquals(
            WritingStyle.AS_SPOKEN,
            StyleSettings().styleFor(AppCategory.EMAIL),
        )
        val s = StyleSettings().withStyle(AppCategory.EMAIL, WritingStyle.FORMAL)
        assertEquals(WritingStyle.FORMAL, s.styleFor(AppCategory.EMAIL))
    }
}
