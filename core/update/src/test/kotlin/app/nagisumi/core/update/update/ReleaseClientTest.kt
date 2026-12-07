// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.update.update

import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class ReleaseClientTest {
    @Test
    fun latestReleaseAndCatalogAreLoadedTogether() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val catalogUrl = server.url("/assets/catalog.json")
            server.enqueue(
                MockResponse().setBody(releaseJson(catalogUrl.toString())),
            )
            server.enqueue(MockResponse().setBody(catalogJson()))
            val base = server.url("/").toString().removeSuffix("/")
            val client = ReleaseClient(apiBase = base, token = "not-for-this-host")

            val result = client.latestCatalog()

            assertEquals("v1.2.0", result.release.tag)
            assertEquals(1, result.catalog.schemaVersion)
            assertEquals("app.nagisumi.files", result.catalog.apps.single().id)
            assertEquals("arm64-v8a", result.catalog.apps.single().assets.single().abi)
            val releaseRequest = server.takeRequest()
            assertEquals(
                "/repos/PouryaFA81/Nagisumi-v2/releases/latest",
                releaseRequest.path,
            )
            assertNull(releaseRequest.getHeader("Authorization"))
            val catalogRequest = server.takeRequest()
            assertEquals("/assets/catalog.json", catalogRequest.path)
            assertEquals("application/octet-stream", catalogRequest.getHeader("Accept"))
            assertNull(catalogRequest.getHeader("Authorization"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun malformedCatalogIsReportedAsAnIoFailure() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val catalogUrl = server.url("/assets/catalog.json")
            server.enqueue(MockResponse().setBody(releaseJson(catalogUrl.toString())))
            server.enqueue(MockResponse().setBody("{\"schemaVersion\":99,\"apps\":[]}"))
            val base = server.url("/").toString().removeSuffix("/")

            try {
                ReleaseClient(apiBase = base).latestCatalog()
                fail("An unsupported catalog schema must fail")
            } catch (error: IOException) {
                assertEquals("Invalid suite catalog", error.message)
            }
        } finally {
            server.shutdown()
        }
    }

    private fun releaseJson(catalogUrl: String) = """
        {"tag_name":"v1.2.0","name":"Nagisumi 1.2.0","body":"Suite release",
         "draft":false,"prerelease":false,"assets":[
          {"name":"catalog.json","url":"$catalogUrl",
           "browser_download_url":"","size":512}]}
    """.trimIndent()

    private fun catalogJson() = """
        {"schemaVersion":1,"apps":[{
          "id":"app.nagisumi.files","name":"Files","summary":"File manager",
          "versionCode":12,"versionName":"1.2.0","minLauncherVersion":1,
          "assets":[{"abi":"arm64-v8a","file":"files.apk","sizeBytes":512,
            "sha256":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"}],
          "certSha256":"bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        }]}
    """.trimIndent()
}
