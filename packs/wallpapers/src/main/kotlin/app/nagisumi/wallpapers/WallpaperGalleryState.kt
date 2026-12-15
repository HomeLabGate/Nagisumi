// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import android.app.WallpaperManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

/** Applying a wallpaper can recreate the activity when system colors change. */
internal class WallpaperGalleryState : ViewModel() {
    private val applier = WallpaperApplier()

    var selected by mutableStateOf<WallpaperEntry?>(null)
        private set
    var choosing by mutableStateOf(false)
        private set
    var applying by mutableStateOf(false)
        private set
    var status by mutableStateOf<ApplyResult?>(null)
        private set

    fun select(entry: WallpaperEntry) {
        if (!applying) {
            selected = entry
            status = null
        }
    }

    fun chooseTarget() {
        if (!applying && selected != null) choosing = true
    }

    fun dismissTarget() {
        choosing = false
    }

    fun apply(context: Context, target: WallpaperTarget) {
        val entry = selected ?: return
        if (applying || !choosing) return
        choosing = false
        applying = true
        status = null
        val app = context.applicationContext
        viewModelScope.launch {
            try {
                status = applier.applyWallpaper(app, entry, target)
            } finally {
                applying = false
            }
        }
    }
}

private suspend fun WallpaperApplier.applyWallpaper(
    context: Context,
    entry: WallpaperEntry,
    target: WallpaperTarget,
): ApplyResult = apply(
    target = target,
    open = { WallpaperIndex.assetPath(entry.id, thumbnail = false)?.let(context.assets::open) },
    set = { stream, flags ->
        val manager = WallpaperManager.getInstance(context)
        if (manager.isWallpaperSupported && manager.isSetWallpaperAllowed) {
            manager.setStream(stream, null, true, flags)
        } else {
            0
        }
    },
)
