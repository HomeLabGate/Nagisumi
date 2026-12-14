// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAddressTest {
    @Test fun blankDoesNotMakeNetworkRequest() {
        assertEquals(WebAddress.Empty, resolveWebAddress("  "))
    }

    @Test fun normalSearchIsEncodedAndUsesHttps() {
        assertEquals(
            WebAddress.Navigation("https://duckduckgo.com/?q=%D8%AA%D8%B3%D8%AA+%2B+ink"),
            resolveWebAddress("تست + ink"),
        )
    }

    @Test fun hostAndPathAreNotSentToSearch() {
        assertEquals(
            WebAddress.Navigation("https://example.org:443/test?q=a%20b"),
            resolveWebAddress(" example.org:443/test?q=a%20b "),
        )
    }

    @Test fun explicitlyTypedHttpPromotesToHttps() {
        assertEquals(
            WebAddress.Navigation("https://example.org/test"),
            resolveWebAddress("HTTP://example.org/test"),
        )
    }

    @Test fun malformedExplicitAddressesAndDangerousSchemesAreNotSentToSearch() {
        listOf(
            "javascript:alert(1)",
            "intent://example.org",
            "data:text/html,test",
            "file:///private",
            "content://example.org/test",
            "//example.org",
            "https://example.org/private file",
            "https://sample:secret@example.org",
            "sample:secret@example.org",
            "https://example.org:99999",
            "example.org:0",
            "https://",
        ).forEach { assertEquals(WebAddress.Invalid, resolveWebAddress(it)) }
    }

    @Test fun onlyValidHttpsIsAllowedForEngineTopLevelNavigation() {
        assertTrue(allowedHttps("https://example.org/"))
        assertTrue(allowedHttps("https://example.org/path#anchor"))
        assertFalse(allowedHttps("http://example.org/"))
        assertFalse(allowedHttps("https://user@example.org/"))
        assertFalse(allowedHttps("https://example.org\\other"))
        assertFalse(allowedHttps("https://example.org\n"))
    }
}
