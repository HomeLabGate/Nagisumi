// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinksTest {
    @Test
    fun deepLinkRoundTripPreservesRouteAndParams() {
        val expected = SuiteDeepLink(
            app = SuiteApp.MUSIC,
            route = "library/now playing",
            params = mapOf("station" to "Night & Day", "theme" to "true black"),
        )
        val link = DeepLinks.build(expected.app, expected.route, expected.params)
        val expectedText = "nagisumi://music/library/now%20playing" +
            "?station=Night%20%26%20Day&theme=true%20black"

        assertEquals(expectedText, link)
        assertEquals(expected, DeepLinks.parse(link))
    }

    @Test
    fun unknownSuiteHostIsRejected() {
        assertNull(DeepLinks.parse("nagisumi://unknown/now-playing"))
    }
}
