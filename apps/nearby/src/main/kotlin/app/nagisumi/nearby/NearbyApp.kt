// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.nearby

import android.app.Application
import app.nagisumi.core.crash.CrashReporter

class NearbyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CrashReporter.install(this, container.crashLog)
    }
}
