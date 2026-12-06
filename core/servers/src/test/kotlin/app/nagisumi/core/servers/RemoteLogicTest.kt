// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.servers

import app.nagisumi.core.servers.accounts.ServerAccount
import app.nagisumi.core.servers.remote.RemoteAuth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteLogicTest {
    @Test
    fun normalisesUrls() {
        assertEquals(
            "https://cloud.example.com",
            ServerAccount.normaliseUrl(" cloud.example.com/ "),
        )
        assertEquals(
            "http://10.0.0.2:8080/nc",
            ServerAccount.normaliseUrl("http://10.0.0.2:8080/nc/index.php"),
        )
        assertEquals(
            "https://music.example.com",
            ServerAccount.normaliseUrl("https://music.example.com/web/"),
        )
    }

    @Test
    fun authHeadersAndResolversArePerServer() {
        val auth = RemoteAuth()
        auth.setHeaders("https://cloud.example.com", mapOf("Authorization" to "x"))
        assertEquals(
            "x",
            auth.headersFor("https://cloud.example.com/remote.php/dav")["Authorization"],
        )
        assertTrue(auth.headersFor("https://cloud.example.com.evil.net/").isEmpty())
        auth.setResolver("subsonic") {
            "https://music.example.com/rest/stream?id=" + it.substringAfterLast('/')
        }
        assertEquals(
            "https://music.example.com/rest/stream?id=7",
            auth.resolve("subsonic:acc/7"),
        )
        assertEquals("content://a", auth.resolve("content://a"))
        assertTrue(auth.isRemote("subsonic:acc/7"))
        assertFalse(auth.isRemote("content://a"))
    }
}
