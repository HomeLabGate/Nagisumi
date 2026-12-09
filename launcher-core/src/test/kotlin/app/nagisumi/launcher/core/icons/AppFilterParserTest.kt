// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core.icons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppFilterParserTest {
    private val fixture = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <iconback img1="iconback" />
            <iconmask img1="iconmask" />
            <iconupon img1="iconupon" />
            <scale factor="0.7" />
            <item component="ComponentInfo{com.example.mail/com.example.mail.MainActivity}"
                drawable="mail" />
            <item component="ComponentInfo{org.example.chat/.ui.HomeActivity}"
                drawable="chat" />
            <item component="net.example.maps/net.example.maps.MapActivity"
                drawable="maps" />
            <item component="ComponentInfo{com.example.mail/com.example.mail.MainActivity}"
                drawable="mail_duplicate" />
            <item component="not-a-component" drawable="broken" />
            <item component="ComponentInfo{com.example.empty/}" drawable="empty" />
            <item drawable="no_component" />
            <calendar component="ComponentInfo{com.example.cal/com.example.cal.Main}"
                prefix="cal_" />
        </resources>
    """.trimIndent()

    @Test
    fun parsesItemsAndFallbackLayers() {
        val map = AppFilterParser.parse(fixture)

        assertEquals(3, map.items.size)
        assertEquals(
            "mail",
            map.drawableFor("com.example.mail", "com.example.mail.MainActivity"),
        )
        // Relative activities in the pack expand against their package.
        assertEquals("chat", map.drawableFor("org.example.chat", ".ui.HomeActivity"))
        assertEquals(
            "chat",
            map.drawableFor("org.example.chat", "org.example.chat.ui.HomeActivity"),
        )
        assertEquals("maps", map.drawableFor("net.example.maps", "net.example.maps.MapActivity"))
        assertNull(map.drawableFor("com.example.other", "com.example.other.Main"))
        assertEquals("iconback", map.iconBack)
        assertEquals("iconmask", map.iconMask)
        assertEquals("iconupon", map.iconUpon)
        assertEquals(0.7f, map.scale, 0.001f)
    }

    @Test
    fun drawableLayerSpellingAndIconsScaleAreAccepted() {
        val map = AppFilterParser.parse(
            """
            <resources>
                <iconback drawable="back" />
                <iconscale factor="0.85" />
            </resources>
            """.trimIndent(),
        )

        assertEquals("back", map.iconBack)
        assertEquals(0.85f, map.scale, 0.001f)
    }

    @Test
    fun blankAndBrokenDocumentsYieldAnEmptyMap() {
        assertEquals(IconPackMap(), AppFilterParser.parse(""))
        assertEquals(IconPackMap(), AppFilterParser.parse("not xml at all"))
        assertEquals(1f, AppFilterParser.parse("<resources/>").scale, 0.001f)
    }

    @Test
    fun componentParsingRejectsMalformedValues() {
        assertNull(IconComponent.parse(null))
        assertNull(IconComponent.parse(""))
        assertNull(IconComponent.parse("ComponentInfo{}"))
        assertNull(IconComponent.parse("/.MainActivity"))
        assertEquals(
            IconComponent("com.example.app", "com.example.app.MainActivity"),
            IconComponent.parse("ComponentInfo{com.example.app/.MainActivity}"),
        )
    }
}
