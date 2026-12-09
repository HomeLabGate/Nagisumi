// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DewtypeProfileImportTest {

    @Test
    fun `imports first enabled server profile and ignores secrets`() {
        val text = """
            {
              "app": "dewtype",
              "formatVersion": 1,
              "profiles": [
                {"name": "On this phone", "engine": "ON_DEVICE", "packId": "en-ru-uk"},
                {
                  "id": "p1", "name": "Home", "preset": "LOCAL_NETWORK_HTTP",
                  "baseUrl": "http://192.168.1.10:8010/", "authType": "BEARER",
                  "sttModel": "whisper-1", "languages": ["en"], "enabled": true,
                  "cleanupEnabled": true, "llmUrl": "https://llm.example.com"
                }
              ],
              "secrets": {"p1": {"bearerToken": "should-not-import"}}
            }
        """.trimIndent()
        val result = DewtypeProfileImport.parse(text)
        assertTrue(result is DewtypeProfileImport.Result.Ok)
        val profile = (result as DewtypeProfileImport.Result.Ok).profile
        assertEquals("Home", profile.name)
        assertEquals("http://192.168.1.10:8010", profile.baseUrl)
        assertEquals(AuthType.BEARER, profile.authType)
        assertEquals("whisper-1", profile.sttModel)
        assertEquals(listOf("en"), profile.languages)
    }

    @Test
    fun `profile without engine field is a server profile`() {
        val text = """
            {"app": "dewtype", "formatVersion": 1, "profiles": [
              {"name": "Old", "baseUrl": "https://stt.example.com", "authType": "NONE"}
            ]}
        """.trimIndent()
        val result = DewtypeProfileImport.parse(text)
        assertTrue(result is DewtypeProfileImport.Result.Ok)
        val profile = (result as DewtypeProfileImport.Result.Ok).profile
        assertEquals(ServerProfile.DEFAULT_STT_MODEL, profile.sttModel)
    }

    @Test
    fun `rejects foreign, newer and serverless exports`() {
        assertTrue(
            DewtypeProfileImport.parse("""{"app": "other", "formatVersion": 1}""")
                is DewtypeProfileImport.Result.Rejected,
        )
        assertTrue(
            DewtypeProfileImport.parse("""{"app": "dewtype", "formatVersion": 99}""")
                is DewtypeProfileImport.Result.Rejected,
        )
        assertTrue(
            DewtypeProfileImport.parse(
                """{"app": "dewtype", "formatVersion": 1, "profiles": [
                  {"name": "Phone", "engine": "ON_DEVICE"}
                ]}""",
            ) is DewtypeProfileImport.Result.Rejected,
        )
        assertTrue(
            DewtypeProfileImport.parse("not json")
                is DewtypeProfileImport.Result.Rejected,
        )
    }

    @Test
    fun `rejects public http url from import`() {
        val text = """
            {"app": "dewtype", "formatVersion": 1, "profiles": [
              {"name": "Bad", "baseUrl": "http://stt.example.com", "authType": "NONE"}
            ]}
        """.trimIndent()
        assertTrue(
            DewtypeProfileImport.parse(text) is DewtypeProfileImport.Result.Rejected,
        )
    }
}
