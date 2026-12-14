// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.content.Context
import android.net.Uri
import app.nagisumi.core.contracts.AccountsContract
import app.nagisumi.core.crash.CrashLogStore
import app.nagisumi.core.servers.accounts.AccountStore
import app.nagisumi.core.servers.accounts.CredentialStore
import app.nagisumi.core.servers.accounts.MusicServers
import app.nagisumi.core.servers.accounts.ServerManager
import app.nagisumi.core.servers.remote.LocalNetworkAccess
import app.nagisumi.core.servers.remote.RemoteAuth
import app.nagisumi.home.data.AppRepository
import app.nagisumi.home.data.DefaultAppResolver
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.data.iconPrefetchKeys
import app.nagisumi.home.data.IconPackRepository
import app.nagisumi.home.data.SettingsRepository
import app.nagisumi.home.widgets.WidgetController
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** Manual DI: one instance per process, created by [NagisumiApp]. */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))
    val credentials = CredentialStore(context)

    // Shared server accounts (task 069): added once in Settings → Servers and
    // served to suite apps through AccountsProvider.
    val accounts = AccountStore(context, credentials)
    val auth = RemoteAuth()
    val http = OkHttpClient.Builder().addInterceptor(auth.interceptor).build()
    val servers = ServerManager(accounts, auth, http, scope)
    val localNetwork = LocalNetworkAccess(context)
    val musicServers = MusicServers(
        accounts,
        servers,
        auth,
        http,
        versionName(context),
    )

    val settingsRepository = SettingsRepository(context, scope)
    val widgets = WidgetController(context, scope) { id ->
        scope.launch { settingsRepository.update { it.withWidgetAdded(id) } }
    }
    val appRepository = AppRepository(context)
    val defaultApps = DefaultAppResolver(context)
    val iconPacks = IconPackRepository(context)
    val iconLoader = IconLoader(
        context,
        appRepository,
        iconPacks,
        settingsRepository.settings,
    )

    init {
        // Let suite apps observing the provider see account changes at once.
        val resolver = context.contentResolver
        // Debug builds serve the provider under "<applicationId>.accounts"
        // (src/debug manifest), so derive the authority from the package name
        // instead of the release constant; notifying an unregistered authority
        // throws SecurityException and crashed the debug launcher on start.
        val uri = Uri.parse(
            "content://${context.packageName}.accounts/${AccountsContract.PATH_ACCOUNTS}",
        )
        scope.launch {
            accounts.accounts.collect {
                runCatching { resolver.notifyChange(uri, null) }
            }
        }
        // Prefetch the first two drawer screens once the app list is known
        // (task 100); cache hits make repeats after package changes cheap.
        scope.launch {
            appRepository.apps.collect { apps ->
                if (apps.isNotEmpty()) {
                    iconLoader.prefetch(
                        iconPrefetchKeys(apps, settingsRepository.settings.value.hidden),
                    )
                }
            }
        }
        // Icon style changes invalidate the icon cache and reload visible icons.
        scope.launch {
            var last: Pair<app.nagisumi.launcher.core.IconStyle, String?>? = null
            settingsRepository.settings.collect { current ->
                val style = current.iconStyle to current.iconPackPackage
                if (last != null && last != style) iconLoader.invalidate()
                last = style
            }
        }
    }

    private fun versionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()
}
