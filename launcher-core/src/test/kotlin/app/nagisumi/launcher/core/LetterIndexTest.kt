// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Test

class LetterIndexTest {
    private fun app(label: String) = AppEntry(
        key = AppKey("p.$label".replace(' ', '_'), "A", 0),
        label = label,
        packageName = "p",
        activityName = "A",
        userId = 0,
        isWorkProfile = false,
    )

    @Test
    fun groupsByFirstLetterWithFirstIndex() {
        val apps = listOf(app("1Password"), app("Alpha"), app("apex"), app("Beta"))
        val index = LetterIndex.build(apps)
        assertEquals(listOf('#' to 0, 'A' to 1, 'B' to 3), index)
    }

    @Test
    fun accentsAndLowercaseMapToBaseLetter() {
        assertEquals('E', LetterIndex.letterOf("édition"))
        assertEquals('Z', LetterIndex.letterOf("  zeta"))
    }

    @Test
    fun mixedPersianAndLatinKeepDisplayOrderAndGroupVariantLetters() {
        val apps = listOf(app("1Tools"), app("آبان"), app("كتاب"), app("کتاب‌ها"),
            app("یادداشت"), app("يادداشت"), app("Alpha"), app("Zebra"))
        assertEquals(
            listOf('#' to 0, 'ا' to 1, 'ک' to 2, 'ی' to 4, 'A' to 6, 'Z' to 7),
            LetterIndex.build(apps),
        )
    }

    @Test
    fun unsupportedScriptsAndEmptyGoUnderHash() {
        assertEquals('#', LetterIndex.letterOf("東京"))
        assertEquals('#', LetterIndex.letterOf(""))
    }
}
