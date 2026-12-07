// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.update.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {
    private fun version(text: String) = requireNotNull(AppVersion.parse(text))

    @Test
    fun versionsCompareNumerically() {
        assertTrue(version("v0.10.0") > version("0.9.3"))
        assertTrue(version("0.6.0") > version("0.5.0-debug"))
        assertEquals(0, version("v0.6.0").compareTo(version("0.6.0-debug")))
        assertTrue(version("1.0.0") > version("1.0.0-beta.1"))
        assertTrue(version("0.6.1") > version("0.6"))
        assertNull(AppVersion.parse("nightly"))
    }

    private val json = """
        {"tag_name":"v0.7.0","name":"Nagisumi 0.7.0","body":"## Changes\n- Suite",
         "html_url":"https://github.com/x/y/releases/tag/v0.7.0",
         "draft":false,"prerelease":false,"assets":[
          {"name":"nagisumi-0.7.0-debug.apk","url":"https://api.github.com/a/1",
           "browser_download_url":"https://github.com/d/1","size":80000000},
          {"name":"nagisumi-0.7.0-universal-release.apk","url":"https://api.github.com/a/2",
           "browser_download_url":"https://github.com/d/2","size":12000000},
          {"name":"nagisumi-0.7.0-arm64-v8a-release.apk","url":"https://api.github.com/a/4",
           "browser_download_url":"https://github.com/d/4","size":9000000},
          {"name":"nagisumi-0.7.0-armeabi-v7a-release.apk","url":"https://api.github.com/a/5",
           "browser_download_url":"https://github.com/d/5","size":9000000},
          {"name":"SHA256SUMS","url":"https://api.github.com/a/3",
           "browser_download_url":"https://github.com/d/3","size":200}]}
    """.trimIndent()

    @Test
    fun parsesReleaseAndPicksMatchingApk() {
        val release = GitHubReleases.parse(json)
        assertEquals("v0.7.0", release.tag)
        assertEquals(5, release.assets.size)
        assertEquals(
            "https://api.github.com/a/2",
            GitHubReleases.pickApk(release, debugBuild = false)?.apiUrl,
        )
        val arm64 = GitHubReleases.pickApk(
            release,
            false,
            listOf("arm64-v8a", "armeabi-v7a", "armeabi"),
        )
        assertEquals("https://api.github.com/a/4", arm64?.apiUrl)
        val arm32 = GitHubReleases.pickApk(
            release,
            false,
            listOf("armeabi-v7a", "armeabi"),
        )
        assertEquals("https://api.github.com/a/5", arm32?.apiUrl)
        val fallback = GitHubReleases.pickApk(release, false, listOf("x86_64"))
        assertEquals("https://api.github.com/a/2", fallback?.apiUrl)
        val debug = GitHubReleases.pickApk(release, debugBuild = true)
        assertEquals("nagisumi-0.7.0-debug.apk", debug?.name)
        assertTrue(GitHubReleases.isNewer(release, "0.6.0"))
        assertFalse(GitHubReleases.isNewer(release, "0.7.0-debug"))
        assertFalse(GitHubReleases.isNewer(release, "0.8.0"))
    }

    @Test
    fun noDebugApkMeansNoDebugUpdate() {
        val release = GitHubReleases.parse(json.replace("nagisumi-0.7.0-debug.apk", "notes.txt"))
        assertNull(GitHubReleases.pickApk(release, debugBuild = true))
    }
}
