// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.apps

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.nagisumi.core.common.Outcome
import app.nagisumi.core.contracts.SuiteCatalogApp
import app.nagisumi.core.contracts.SuiteCatalogAsset
import app.nagisumi.core.update.update.AbiPicker
import app.nagisumi.core.update.update.ApkVerifier
import app.nagisumi.core.update.update.GitHubReleases
import app.nagisumi.core.update.update.InstallState
import app.nagisumi.core.update.update.ReleaseAsset
import app.nagisumi.core.update.update.ReleaseClient
import app.nagisumi.core.update.update.ReleaseInfo
import app.nagisumi.core.update.update.SuiteInstaller
import app.nagisumi.home.NagisumiApp
import app.nagisumi.home.R
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request

/** Install state of one catalog app on this device. */
enum class SuiteInstallState { NOT_INSTALLED, INSTALLED, UPDATE_AVAILABLE }

/** What the package manager knows about an installed suite app. */
data class InstalledSuiteApp(val versionCode: Long, val versionName: String?)

/** One catalog row: the app, the asset for this device's ABI, and its state. */
data class SuiteAppRow(
    val app: SuiteCatalogApp,
    val asset: SuiteCatalogAsset?,
    val installed: InstalledSuiteApp?,
    val downloadUrl: String? = null,
) {
    val state: SuiteInstallState
        get() = suiteInstallState(app.versionCode, installed)
}

/** Why loading the catalog failed, so the screen can pick friendly wording. */
enum class SuiteCatalogError { NO_RELEASE, UNREACHABLE }

/** Live progress of one queued install, keyed by catalog app id in the UI state. */
sealed interface SuiteInstallProgress {
    data object Queued : SuiteInstallProgress
    data class Downloading(val percent: Int?) : SuiteInstallProgress
    data object Verifying : SuiteInstallProgress
    data object WaitingForUser : SuiteInstallProgress
    data object Installed : SuiteInstallProgress
    data class Failed(val reason: String) : SuiteInstallProgress
}

data class SuiteAppsUiState(
    val loading: Boolean = false,
    val checked: Boolean = false,
    val rows: List<SuiteAppRow> = emptyList(),
    val launcherRow: SuiteAppRow? = null,
    val error: SuiteCatalogError? = null,
    val hasToken: Boolean = false,
    val installs: Map<String, SuiteInstallProgress> = emptyMap(),
    val installRows: Map<String, SuiteAppRow> = emptyMap(),
) {
    /** Installed apps (launcher first) with a newer catalog/release version. */
    val updates: List<SuiteAppRow>
        get() = updateRows(rows, launcherRow)

    // Settings lists new installs and jobs missing from a refreshed catalog,
    // without duplicating the updates already shown below its check button.
    val settingsInstalls: List<Pair<SuiteAppRow, SuiteInstallProgress>>
        get() {
            val updateIds = updates.mapTo(mutableSetOf()) { it.app.id }
            return installRows.values.mapNotNull { row ->
                val progress = installs[row.app.id]
                if (row.app.id in updateIds || progress == null ||
                    progress == SuiteInstallProgress.Installed
                ) null else row to progress
            }
        }

}

/** A newer catalog versionCode than the installed one means an update is waiting. */
fun suiteInstallState(
    catalogVersionCode: Long,
    installed: InstalledSuiteApp?,
): SuiteInstallState = when {
    installed == null -> SuiteInstallState.NOT_INSTALLED
    catalogVersionCode > installed.versionCode -> SuiteInstallState.UPDATE_AVAILABLE
    else -> SuiteInstallState.INSTALLED
}

/** ReleaseClient reports HTTP failures as "GitHub answered HTTP <code>". */
fun suiteCatalogError(error: Throwable): SuiteCatalogError =
    if (error is IOException && error.message?.contains("HTTP 404") == true) {
        SuiteCatalogError.NO_RELEASE
    } else {
        SuiteCatalogError.UNREACHABLE
    }

/** Whole percent downloaded, or null when the total size is unknown. */
fun downloadPercent(doneBytes: Long, totalBytes: Long): Int? =
    if (totalBytes <= 0L) {
        null
    } else {
        (doneBytes * 100 / totalBytes).toInt().coerceIn(0, 100)
    }

/** Only an idle row with a downloadable asset for this ABI can start installing. */
fun canStartInstall(row: SuiteAppRow, progress: SuiteInstallProgress?): Boolean =
    row.asset != null && row.downloadUrl != null &&
        row.state != SuiteInstallState.INSTALLED &&
        (progress == null || progress is SuiteInstallProgress.Failed)

/** An installer that ends without a final result is not a successful installation. */
internal suspend fun awaitInstallResult(
    states: Flow<InstallState>,
    onPending: () -> Unit,
): InstallState? = states.onEach {
    if (it != InstallState.Success && it !is InstallState.Failure) onPending()
}.firstOrNull { it == InstallState.Success || it is InstallState.Failure }

/** Rows that can update: installed, with a newer version waiting. */
fun updateRows(rows: List<SuiteAppRow>, launcherRow: SuiteAppRow?): List<SuiteAppRow> =
    listOfNotNull(launcherRow?.takeIf { it.state == SuiteInstallState.UPDATE_AVAILABLE }) +
        rows.filter { it.state == SuiteInstallState.UPDATE_AVAILABLE }

/**
 * The launcher's own APK in a release: `nagisumi-home-<version>-<abi>-<type>.apk`,
 * preferring this device's ABI order, then universal, matching the build type.
 */
fun pickLauncherAsset(
    assets: List<ReleaseAsset>,
    supportedAbis: List<String>,
    debugBuild: Boolean,
): ReleaseAsset? {
    val type = if (debugBuild) "debug" else "release"
    val candidates = assets.filter {
        it.name.startsWith("nagisumi-home-") && it.name.endsWith("-$type.apk")
    }
    return supportedAbis.firstNotNullOfOrNull { abi ->
        candidates.firstOrNull { it.name.endsWith("-$abi-$type.apk") }
    } ?: candidates.firstOrNull { it.name.endsWith("-universal-$type.apk") }
}

/**
 * Settings → Apps: the suite catalog from the latest GitHub release, plus
 * download → verify → install for each app. Nothing touches the network
 * until a screen asks: the first catalog visit in Apps or setup loads it;
 * Settings → Updates can explicitly check again. Installs queue and
 * run one at a time.
 */
class SuiteAppsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as NagisumiApp).container
    private val _state = MutableStateFlow(
        SuiteAppsUiState(hasToken = container.credentials.get(TOKEN_KEY) != null),
    )
    val state: StateFlow<SuiteAppsUiState> = _state.asStateFlow()

    private val http = OkHttpClient.Builder().cache(null).build()
    private val installQueue = ArrayDeque<SuiteAppRow>()
    private var installWorker: Job? = null

    /** Arrival in another screen doesn't start a second request or reset the last one. */
    fun ensureCatalog() {
        if (!_state.value.checked) refresh()
    }

    fun refresh() {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val token = container.credentials.get(TOKEN_KEY)
            val client = ReleaseClient(token = token)
            runCatching {
                val suiteRelease = client.latestCatalog()
                // The launcher is not in the catalog; its hash is in
                // SHA256SUMS. A missing sums file only hides self-update.
                val sums = runCatching { client.sums(suiteRelease.release) }
                    .getOrElse {
                        if (it is CancellationException) throw it
                        emptyMap()
                    }
                suiteRelease to sums
            }
                .onSuccess { (suiteRelease, sums) ->
                    _state.update {
                        it.copy(
                            loading = false,
                            checked = true,
                            error = null,
                            rows = suiteRelease.catalog.apps.map { app ->
                                row(app, suiteRelease.release.assets)
                            },
                            launcherRow = launcherRow(suiteRelease.release, sums),
                            installs = it.installs.filterValues {
                                it != SuiteInstallProgress.Installed
                            },
                            installRows = it.installRows.filterKeys { id ->
                                it.installs[id] != SuiteInstallProgress.Installed
                            },
                        )
                    }
                }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    _state.update {
                        it.copy(
                            loading = false,
                            checked = true,
                            error = suiteCatalogError(error),
                        )
                    }
                }
        }
    }

    /** Optional token for the private-repo phase; blank clears it. */
    fun saveToken(raw: String) {
        val token = raw.trim()
        if (token.isEmpty()) {
            container.credentials.remove(TOKEN_KEY)
        } else {
            container.credentials.put(TOKEN_KEY, token)
        }
        _state.update { it.copy(hasToken = token.isNotEmpty()) }
        refresh()
    }

    /** Queue one install; the queue drains strictly one app at a time. */
    fun install(row: SuiteAppRow) {
        if (!canStartInstall(row, _state.value.installs[row.app.id])) return
        installQueue.addLast(row)
        _state.update {
            it.copy(
                installs = it.installs + (row.app.id to SuiteInstallProgress.Queued),
                installRows = it.installRows + (row.app.id to row),
            )
        }
        if (installWorker?.isActive == true) return
        installWorker = viewModelScope.launch {
            while (installQueue.isNotEmpty()) {
                runInstall(installQueue.removeFirst())
            }
        }
    }

    /** Queue every available update, launcher included, one at a time. */
    fun updateAll() {
        _state.value.updates.forEach(::install)
    }

    private suspend fun runInstall(row: SuiteAppRow) {
        val app = getApplication<Application>()
        val asset = row.asset ?: return
        val url = row.downloadUrl ?: return
        val dir = File(app.cacheDir, "suite").apply { mkdirs() }
        val apk = File(dir, asset.file.substringAfterLast('/'))
        try {
            setProgress(row.app.id, SuiteInstallProgress.Downloading(null))
            download(url, apk, asset.sizeBytes) { percent ->
                setProgress(row.app.id, SuiteInstallProgress.Downloading(percent))
            }
            setProgress(row.app.id, SuiteInstallProgress.Verifying)
            verify(row, asset, apk)?.let { reason ->
                setProgress(row.app.id, SuiteInstallProgress.Failed(reason))
                return
            }
            val result = awaitInstallResult(SuiteInstaller(app).install(apk)) {
                setProgress(row.app.id, SuiteInstallProgress.WaitingForUser)
            }
            when (result) {
                InstallState.Success -> {
                    refreshInstalled(row.app.id)
                    setProgress(row.app.id, SuiteInstallProgress.Installed)
                }
                else -> setProgress(
                    row.app.id,
                    SuiteInstallProgress.Failed(
                        (result as? InstallState.Failure)?.message
                            ?: app.getString(R.string.suite_apps_install_failed),
                    ),
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            setProgress(
                row.app.id,
                SuiteInstallProgress.Failed(
                    error.message ?: app.getString(R.string.suite_apps_install_failed),
                ),
            )
        } finally {
            apk.delete()
        }
    }

    /** Stream the APK to cache, reporting whole-percent progress as it lands. */
    private suspend fun download(
        url: String,
        dest: File,
        expectedBytes: Long,
        onPercent: (Int?) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val token = container.credentials.get(TOKEN_KEY)
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/octet-stream")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .build()
            .let { built ->
                // The token only ever goes to api.github.com, never to the
                // signed download host the API redirects to.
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
            if (!response.isSuccessful) {
                throw IOException("GitHub answered HTTP ${response.code}")
            }
            val body = response.body
            val total = body.contentLength().takeIf { it > 0 } ?: expectedBytes
            var done = 0L
            var lastPercent: Int? = null
            body.byteStream().use { input ->
                dest.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DOWNLOAD_BUFFER)
                    while (true) {
                        ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        done += count
                        val percent = downloadPercent(done, total)
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onPercent(percent)
                        }
                    }
                }
            }
        }
    }

    /** Null when the APK may install; otherwise the reason it must not. */
    private suspend fun verify(
        row: SuiteAppRow,
        asset: SuiteCatalogAsset,
        apk: File,
    ): String? = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        // Suite apps are signed with the launcher's own key; a catalog that
        // names any other cert is not ours to install from.
        val ownCert = ownCertSha256()
        if (ownCert == null ||
            !ownCert.equals(normalizeDigest(row.app.certSha256), ignoreCase = true)
        ) {
            return@withContext app.getString(R.string.suite_apps_cert_mismatch)
        }
        when (
            val result = ApkVerifier(app).verify(
                file = apk,
                expectedPackage = row.app.id,
                expectedSha256 = asset.sha256,
                expectedCertSha256 = row.app.certSha256,
            )
        ) {
            is Outcome.Ok -> null
            is Outcome.Err -> result.message
        }
    }

    private fun ownCertSha256(): String? {
        val app = getApplication<Application>()
        val flags = PackageManager.PackageInfoFlags.of(
            PackageManager.GET_SIGNING_CERTIFICATES.toLong(),
        )
        val info = try {
            app.packageManager.getPackageInfo(app.packageName, flags)
        } catch (notFound: PackageManager.NameNotFoundException) {
            return null
        }
        val signer = info.signingInfo?.apkContentsSigners?.singleOrNull() ?: return null
        return MessageDigest.getInstance("SHA-256").digest(signer.toByteArray())
            .joinToString("") { byte -> "%02x".format(Locale.ROOT, byte.toInt() and 0xff) }
    }

    private fun normalizeDigest(value: String): String =
        value.replace(":", "").replace(" ", "")

    private fun setProgress(appId: String, progress: SuiteInstallProgress) {
        _state.update { it.copy(installs = it.installs + (appId to progress)) }
    }

    /** Re-read one row's installed version after a successful install. */
    private fun refreshInstalled(appId: String) {
        _state.update { state ->
            state.copy(
                launcherRow = state.launcherRow?.let { row ->
                    if (row.app.id == appId) {
                        row.copy(installed = installed(row.app.id))
                    } else {
                        row
                    }
                },
                rows = state.rows.map { row ->
                    if (row.app.id == appId) {
                        row.copy(
                            installed = installed(row.app.id)
                                ?: installed("${row.app.id}.debug"),
                        )
                    } else {
                        row
                    }
                },
            )
        }
    }

    private fun row(app: SuiteCatalogApp, releaseAssets: List<ReleaseAsset>): SuiteAppRow {
        val asset = AbiPicker.pick(app.assets, Build.SUPPORTED_ABIS)
        val releaseAsset = asset?.let { picked ->
            releaseAssets.firstOrNull { it.name.equals(picked.file, ignoreCase = true) }
        }
        return SuiteAppRow(
            app = app,
            asset = asset,
            installed = installed(app.id) ?: installed("${app.id}.debug"),
            downloadUrl = releaseAsset?.apiUrl?.ifBlank { releaseAsset.downloadUrl },
        )
    }

    /**
     * The launcher as a catalog-style row, so self-update runs through the
     * same download → verify → install queue. Its versionCode is only a
     * newer/not-newer marker against the installed one; the release tag
     * decides. Null when the release has no APK or hash for this build.
     */
    private fun launcherRow(
        release: ReleaseInfo,
        sums: Map<String, String>,
    ): SuiteAppRow? {
        val app = getApplication<Application>()
        val own = installed(app.packageName) ?: return null
        val debugBuild = app.packageName.endsWith(".debug")
        val releaseAsset = pickLauncherAsset(
            release.assets,
            Build.SUPPORTED_ABIS.asList(),
            debugBuild,
        ) ?: return null
        val sha256 = sums[releaseAsset.name] ?: return null
        val abi = Build.SUPPORTED_ABIS.firstOrNull {
            releaseAsset.name.endsWith("-$it-${if (debugBuild) "debug" else "release"}.apk")
        } ?: "universal"
        val newer = GitHubReleases.isNewer(release, own.versionName.orEmpty())
        val catalogApp = SuiteCatalogApp(
            id = app.packageName,
            name = app.getString(R.string.updates_launcher_name),
            summary = "",
            versionCode = own.versionCode + if (newer) 1 else 0,
            versionName = release.tag.removePrefix("v"),
            minLauncherVersion = 0,
            assets = listOf(
                SuiteCatalogAsset(abi, releaseAsset.name, releaseAsset.size, sha256),
            ),
            certSha256 = ownCertSha256().orEmpty(),
        )
        return SuiteAppRow(
            app = catalogApp,
            asset = catalogApp.assets.first(),
            installed = own,
            downloadUrl = releaseAsset.apiUrl.ifBlank { releaseAsset.downloadUrl },
        )
    }

    private fun installed(packageName: String): InstalledSuiteApp? = try {
        val info = getApplication<Application>().packageManager
            .getPackageInfo(packageName, 0)
        InstalledSuiteApp(info.longVersionCode, info.versionName)
    } catch (notFound: PackageManager.NameNotFoundException) {
        null
    }

    private companion object {
        const val TOKEN_KEY = "github-release-token"
        const val DOWNLOAD_BUFFER = 64 * 1024
    }
}
