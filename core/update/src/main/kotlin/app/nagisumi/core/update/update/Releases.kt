// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.update.update

import app.nagisumi.core.common.Outcome
import app.nagisumi.core.contracts.SuiteCatalog
import app.nagisumi.core.contracts.SuiteCatalogAsset
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/** "v0.6.0", "0.6.0-debug", "0.10.1-beta.2" as a comparable version. */
data class AppVersion(val parts: List<Int>, val pre: String?) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int {
        for (index in 0 until maxOf(parts.size, other.parts.size)) {
            val comparison = parts.getOrElse(index) { 0 }
                .compareTo(other.parts.getOrElse(index) { 0 })
            if (comparison != 0) return comparison
        }
        return when {
            pre == other.pre -> 0
            pre == null -> 1 // A final release beats its pre-releases.
            other.pre == null -> -1
            else -> pre.compareTo(other.pre)
        }
    }

    override fun toString() = parts.joinToString(".") + (pre?.let { "-$it" } ?: "")

    companion object {
        fun parse(raw: String): AppVersion? {
            val trimmed = raw.trim().removePrefix("v").removePrefix("V").substringBefore('+')
                .removeSuffix("-debug").removeSuffix("-release")
            val core = trimmed.substringBefore('-')
            val pre = trimmed.substringAfter('-', "").ifBlank { null }
            val numbers = core.split('.').map { it.toIntOrNull() ?: return null }
            return if (numbers.isEmpty()) null else AppVersion(numbers, pre)
        }
    }
}

data class ReleaseAsset(
    val name: String,
    val apiUrl: String,
    val downloadUrl: String,
    val size: Long,
)

data class ReleaseInfo(
    val tag: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val draft: Boolean,
    val prerelease: Boolean,
    val assets: List<ReleaseAsset>,
) {
    val version: AppVersion? get() = AppVersion.parse(tag)
}

object GitHubReleases {
    const val REPO = "PouryaFA81/Nagisumi-v2"
    const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    const val PAGE_URL = "https://github.com/$REPO/releases"

    fun parse(json: String, repo: String = REPO): ReleaseInfo {
        val root = JSONObject(json)
        val array = root.optJSONArray("assets")
        val assets = (0 until (array?.length() ?: 0)).mapNotNull { index ->
            val asset = array?.getJSONObject(index) ?: return@mapNotNull null
            ReleaseAsset(
                name = asset.optString("name"),
                apiUrl = asset.optString("url"),
                downloadUrl = asset.optString("browser_download_url"),
                size = asset.optLong("size"),
            )
        }
        return ReleaseInfo(
            tag = root.optString("tag_name"),
            title = root.optString("name").ifBlank { root.optString("tag_name") },
            notes = root.optString("body"),
            htmlUrl = root.optString("html_url").ifBlank { "https://github.com/$repo/releases" },
            draft = root.optBoolean("draft"),
            prerelease = root.optBoolean("prerelease"),
            assets = assets,
        )
    }

    /** Pick an ABI-specific self-update, with universal and legacy-name fallbacks. */
    fun pickApk(
        release: ReleaseInfo,
        debugBuild: Boolean,
        abis: List<String> = emptyList(),
    ): ReleaseAsset? {
        val apks = release.assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        if (debugBuild) {
            return apks.firstOrNull { it.name.endsWith("-universal-debug.apk") }
                ?: apks.firstOrNull { it.name.endsWith("-debug.apk") }
        }
        val releaseApks = apks.filter { it.name.endsWith("-release.apk") }
        return abis.firstNotNullOfOrNull { abi ->
            releaseApks.firstOrNull { it.name.endsWith("-$abi-release.apk") }
        } ?: releaseApks.firstOrNull { it.name.endsWith("-universal-release.apk") }
            ?: releaseApks.firstOrNull()
            ?: apks.firstOrNull { !it.name.contains("debug") }
    }

    fun isNewer(release: ReleaseInfo, current: String): Boolean {
        val released = release.version ?: return false
        val installed = AppVersion.parse(current) ?: return true
        return released > installed
    }
}

/** Catalog ABI preference follows Android's supported-ABI order, then universal. */
object AbiPicker {
    fun pick(
        assets: List<SuiteCatalogAsset>,
        supportedAbis: Array<out String>,
    ): SuiteCatalogAsset? = pick(assets, supportedAbis.asList())

    fun pick(
        assets: List<SuiteCatalogAsset>,
        supportedAbis: List<String>,
    ): SuiteCatalogAsset? = supportedAbis.firstNotNullOfOrNull { abi ->
        assets.firstOrNull { it.abi.equals(abi, ignoreCase = true) }
    } ?: assets.firstOrNull { it.abi.equals("universal", ignoreCase = true) }
}

data class SuiteRelease(val release: ReleaseInfo, val catalog: SuiteCatalog)

/** Tap-driven GitHub client. Tokens are attached only to HTTPS requests to api.github.com. */
class ReleaseClient(
    shared: OkHttpClient = OkHttpClient(),
    private val repo: String = GitHubReleases.REPO,
    private val token: String? = null,
    private val apiBase: String = "https://api.github.com",
) {
    /** No disk cache: release metadata and APKs must never be served stale. */
    private val http = shared.newBuilder().cache(null).build()

    suspend fun latestRelease(): ReleaseInfo = get(
        url = "$apiBase/repos/$repo/releases/latest",
        accept = "application/vnd.github+json",
    ) { GitHubReleases.parse(it, repo) }

    suspend fun catalog(release: ReleaseInfo): SuiteCatalog {
        val asset = release.assets.firstOrNull { it.name.equals(CATALOG_ASSET, true) }
            ?: throw IOException("Release has no $CATALOG_ASSET asset")
        val url = asset.apiUrl.ifBlank { asset.downloadUrl }
        if (url.isBlank()) throw IOException("Catalog asset has no download URL")
        return get(url, "application/octet-stream") { text ->
            when (val result = SuiteCatalog.parse(text)) {
                is Outcome.Ok -> result.value
                is Outcome.Err -> throw IOException("Invalid suite catalog", result.error)
            }
        }
    }

    /** SHA-256 sums published with the release; empty when it has none. */
    suspend fun sums(release: ReleaseInfo): Map<String, String> {
        val asset = release.assets.firstOrNull { it.name.equals(SUMS_ASSET, true) }
            ?: return emptyMap()
        val url = asset.apiUrl.ifBlank { asset.downloadUrl }
        if (url.isBlank()) return emptyMap()
        return get(url, "application/octet-stream") { Sha256Sums.parse(it) }
    }

    /** Fetch the latest release and the suite catalog belonging to that same release. */
    suspend fun latestCatalog(): SuiteRelease {
        val release = latestRelease()
        return SuiteRelease(release, catalog(release))
    }

    private suspend fun <T> get(
        url: String,
        accept: String,
        parse: (String) -> T,
    ): T = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", accept)
            .header("X-GitHub-Api-Version", "2022-11-28")
            .build()
            .let { built ->
                val httpsGitHub = built.url.scheme == "https" &&
                    built.url.host == "api.github.com"
                if (httpsGitHub && !token.isNullOrBlank()) {
                    built.newBuilder()
                        .header("Authorization", "Bearer ${token.trim()}")
                        .build()
                } else {
                    built
                }
            }
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("GitHub answered HTTP ${response.code}")
            parse(response.body.string())
        }
    }

    private companion object {
        const val CATALOG_ASSET = "catalog.json"
        const val SUMS_ASSET = "SHA256SUMS"
    }
}

/** Parses `sha256sum` output: "<hex>  <filename>" per line. */
object Sha256Sums {
    fun parse(text: String): Map<String, String> =
        text.lineSequence().mapNotNull { line ->
            val parts = line.trim().split(Regex("\\s+"), limit = 2)
            val digest = parts.getOrNull(0)?.lowercase()
            val name = parts.getOrNull(1)?.trim()?.removePrefix("*")
            if (digest != null && name != null &&
                digest.length == 64 && digest.all { it in '0'..'9' || it in 'a'..'f' }
            ) {
                name to digest
            } else {
                null
            }
        }.toMap()
}
