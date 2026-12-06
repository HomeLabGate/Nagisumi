// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.content.Context
import app.nagisumi.home.data.AppRepository
import app.nagisumi.home.data.IconLoader

/** Manual DI: one instance per process, created by [NagisumiApp]. */
class AppContainer(context: Context) {
    val appRepository = AppRepository(context)
    val iconLoader = IconLoader(appRepository)
}
