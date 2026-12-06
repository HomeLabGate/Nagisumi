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
    fun nonLatinAndEmptyGoUnderHash() {
        assertEquals('#', LetterIndex.letterOf("سلام"))
        assertEquals('#', LetterIndex.letterOf(""))
    }
}
