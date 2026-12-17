// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KakehashiContractTest {
    @Test
    fun contractValuesArePinned() {
        assertEquals("app.nagisumi.kakehashi", KakehashiContract.PACKAGE_NAME)
        assertEquals(
            "app.nagisumi.kakehashi.action.INTEGRATION",
            KakehashiContract.SERVICE_ACTION,
        )
        assertEquals("app.nagisumi.kakehashi.action.PAIR", KakehashiContract.PAIR_ACTION)
        assertEquals(1, KakehashiContract.PROTOCOL_VERSION)
        assertEquals(32_000, KakehashiContract.MAX_CHAT_INPUT_CHARS)
        assertEquals(8_000, KakehashiContract.MAX_REWRITE_INPUT_CHARS)
    }

    @Test
    fun onlyStatusChatAndRewriteAreCapabilities() {
        assertEquals(
            listOf("status", "chat", "rewrite"),
            KakehashiContract.capabilities,
        )
        assertFalse(KakehashiContract.isCapability("tools"))
        assertFalse(KakehashiContract.isCapability("workspace"))
    }

    @Test
    fun errorCodesAndRewriteStylesArePinned() {
        assertTrue(KakehashiContract.isErrorCode("PAIRING_REQUIRED"))
        assertTrue(KakehashiContract.isErrorCode("CAPABILITY_DENIED"))
        assertFalse(KakehashiContract.isErrorCode("SOMETHING_ELSE"))
        assertEquals(
            listOf("FIX", "SHORTER", "FORMAL", "FRIENDLY", "LIST", "CUSTOM"),
            KakehashiContract.rewriteStyles,
        )
    }

    @Test
    fun kakehashiIsNotASuiteAppYet() {
        assertTrue(
            SuiteApp.entries.none { it.applicationId == KakehashiContract.PACKAGE_NAME },
        )
    }
}
