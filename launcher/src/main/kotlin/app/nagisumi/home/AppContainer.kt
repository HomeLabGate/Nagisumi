// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.content.Context
import app.nagisumi.home.data.AppRepository
import app.nagisumi.home.data.DefaultAppResolver
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual DI: one instance per process, created by [NagisumiApp]. */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settingsRepository = SettingsRepository(context, scope)
    val appRepository = AppRepository(context)
    val defaultApps = DefaultAppResolver(context)
    val iconLoader = IconLoader(appRepository)
}
