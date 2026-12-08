// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.content.Context
import app.nagisumi.core.crash.CrashLogStore
import app.nagisumi.core.servers.accounts.CredentialStore
import app.nagisumi.home.data.AppRepository
import app.nagisumi.home.data.DefaultAppResolver
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.data.SettingsRepository
import app.nagisumi.home.widgets.WidgetController
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual DI: one instance per process, created by [NagisumiApp]. */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))
    val credentials = CredentialStore(context)
    val settingsRepository = SettingsRepository(context, scope)
    val widgets = WidgetController(context) { id ->
        scope.launch { settingsRepository.update { it.withWidgetAdded(id) } }
    }
    val appRepository = AppRepository(context)
    val defaultApps = DefaultAppResolver(context)
    val iconLoader = IconLoader(appRepository)
}
