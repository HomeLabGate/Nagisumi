// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.apps

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.nagisumi.core.contracts.SuiteCatalogApp
import app.nagisumi.core.contracts.SuiteCatalogAsset
import app.nagisumi.core.update.update.AbiPicker
import app.nagisumi.core.update.update.ReleaseClient
import app.nagisumi.home.NagisumiApp
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Install state of one catalog app on this device. */
enum class SuiteInstallState { NOT_INSTALLED, INSTALLED, UPDATE_AVAILABLE }

/** What the package manager knows about an installed suite app. */
data class InstalledSuiteApp(val versionCode: Long, val versionName: String?)

/** One catalog row: the app, the asset for this device's ABI, and its state. */
data class SuiteAppRow(
    val app: SuiteCatalogApp,
    val asset: SuiteCatalogAsset?,
    val installed: InstalledSuiteApp?,
) {
    val state: SuiteInstallState
        get() = suiteInstallState(app.versionCode, installed)
}

/** Why loading the catalog failed, so the screen can pick friendly wording. */
enum class SuiteCatalogError { NO_RELEASE, UNREACHABLE }

data class SuiteAppsUiState(
    val loading: Boolean = true,
    val rows: List<SuiteAppRow> = emptyList(),
    val error: SuiteCatalogError? = null,
    val hasToken: Boolean = false,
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

/**
 * Settings → Apps: the suite catalog from the latest GitHub release.
 * Tap-to-refresh only; nothing polls in the background.
 */
class SuiteAppsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as NagisumiApp).container
    private val _state = MutableStateFlow(
        SuiteAppsUiState(hasToken = container.credentials.get(TOKEN_KEY) != null),
    )
    val state: StateFlow<SuiteAppsUiState> = _state.asStateFlow()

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
                            rows = suiteRelease.catalog.apps.map { app -> row(app) },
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

    private fun row(app: SuiteCatalogApp): SuiteAppRow = SuiteAppRow(
        app = app,
        asset = AbiPicker.pick(app.assets, Build.SUPPORTED_ABIS),
        installed = installed(app.id) ?: installed("${app.id}.debug"),
    )

    private fun installed(packageName: String): InstalledSuiteApp? = try {
        val info = getApplication<Application>().packageManager
            .getPackageInfo(packageName, 0)
        InstalledSuiteApp(info.longVersionCode, info.versionName)
    } catch (notFound: PackageManager.NameNotFoundException) {
        null
    }

    private companion object {
        const val TOKEN_KEY = "github-release-token"
    }
}
