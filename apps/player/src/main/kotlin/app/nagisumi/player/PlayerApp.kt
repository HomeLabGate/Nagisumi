// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player

import android.app.Application
import app.nagisumi.core.crash.CrashReporter
import app.nagisumi.player.fullplayer.VlcEngine

class PlayerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CrashReporter.install(this, container.crashLog)
        // Build libVLC's font cache in the background on a fresh install, so the
        // first video does not wait for the system-font scan (see VlcEngine).
        VlcEngine.warmFontCache(this, container.appScope)
    }
}
