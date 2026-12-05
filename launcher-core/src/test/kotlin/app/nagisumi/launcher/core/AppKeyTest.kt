// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppKeyTest {
    @Test
    fun serializationRoundTripsPersonalAndWorkProfiles() {
        val keys = listOf(
            AppKey("com.example.mail", "com.example.mail.MainActivity", 0),
            AppKey("org.example.chat", ".ui.HomeActivity", 10),
        )

        keys.forEach { key ->
            assertEquals(key, AppKey.parse(key.serialize()))
        }
    }

    @Test
    fun serializationUsesStableComponentOrder() {
        val key = AppKey("com.example.app", "com.example.app.MainActivity", 10)

        assertEquals(
            "com.example.app|com.example.app.MainActivity|10",
            key.serialize(),
        )
    }

    @Test
    fun parseRejectsMalformedKeys() {
        val malformed = listOf(
            "",
            "com.example.app",
            "com.example.app|MainActivity",
            "com.example.app|MainActivity|ten",
            "|MainActivity|0",
            "com.example.app||0",
            "com.example.app|MainActivity|0|extra",
        )

        malformed.forEach { value ->
            assertNull(value, AppKey.parse(value))
        }
    }
}
