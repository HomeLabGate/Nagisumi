// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import app.nagisumi.core.crash.CrashReporter

class NagisumiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        enableStrictModeInDebug()
        container = AppContainer(this)
        CrashReporter.install(this, container.crashLog)
    }

    /**
     * Task 100: surface main-thread disk/network work and leaked closables in
     * debug builds. Log-only penalties, so a violation never crashes the
     * launcher; release builds skip StrictMode entirely.
     */
    private fun enableStrictModeInDebug() {
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!debuggable) return
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .penaltyLog()
                .build(),
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects()
                .detectLeakedRegistrationObjects()
                .penaltyLog()
                .build(),
        )
    }
}
