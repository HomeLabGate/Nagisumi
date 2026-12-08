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
import app.nagisumi.core.update.update.InstallState
import app.nagisumi.core.update.update.ReleaseAsset
import app.nagisumi.core.update.update.ReleaseClient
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val loading: Boolean = true,
    val rows: List<SuiteAppRow> = emptyList(),
    val error: SuiteCatalogError? = null,
    val hasToken: Boolean = false,
    val installs: Map<String, SuiteInstallProgress> = emptyMap(),
)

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

/**
 * Settings → Apps: the suite catalog from the latest GitHub release, plus
 * download → verify → install for each app. Tap-to-refresh only; installs
 * queue and run one at a time.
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

    init {
        refresh()
    }

    fun refresh() {
        if (_state.value.loading && _state.value.rows.isNotEmpty()) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val token = container.credentials.get(TOKEN_KEY)
            runCatching { ReleaseClient(token = token).latestCatalog() }
                .onSuccess { suiteRelease ->
                    _state.update {
                        it.copy(
                            loading = false,
                            error = null,
                            rows = suiteRelease.catalog.apps.map { app ->
                                row(app, suiteRelease.release.assets)
                            },
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(loading = false, error = suiteCatalogError(error))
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
        setProgress(row.app.id, SuiteInstallProgress.Queued)
        if (installWorker?.isActive == true) return
        installWorker = viewModelScope.launch {
            while (installQueue.isNotEmpty()) {
                runInstall(installQueue.removeFirst())
            }
        }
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
            var failure: String? = null
            SuiteInstaller(app).install(apk).collect { installState ->
                when (installState) {
                    InstallState.Preparing, InstallState.Committing,
                    is InstallState.Writing, InstallState.AwaitingUserAction,
                    -> setProgress(row.app.id, SuiteInstallProgress.WaitingForUser)
                    InstallState.Success ->
                        setProgress(row.app.id, SuiteInstallProgress.Installed)
                    is InstallState.Failure -> failure = installState.message
                }
            }
            val reason = failure
            if (reason != null) {
                setProgress(row.app.id, SuiteInstallProgress.Failed(reason))
            } else {
                refreshInstalled(row.app.id)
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
