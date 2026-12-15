// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import android.app.WallpaperManager
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

internal enum class WallpaperTarget(val flags: Int) {
    HOME(WallpaperManager.FLAG_SYSTEM),
    LOCK(WallpaperManager.FLAG_LOCK),
    BOTH(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
}

internal enum class ApplyResult { APPLIED, FAILED, BUSY }

/** One blocking wallpaper write at a time, even if the gallery is recreated mid-write. */
internal class WallpaperApplier(private val io: CoroutineDispatcher = Dispatchers.IO) {
    private val writing = Mutex()

    suspend fun apply(
        target: WallpaperTarget,
        open: () -> InputStream?,
        set: (InputStream, Int) -> Int,
    ): ApplyResult {
        if (!writing.tryLock()) return ApplyResult.BUSY
        try {
            return withContext(io) {
                try {
                    val id = open()?.use { set(it, target.flags) } ?: 0
                    if (id > 0) ApplyResult.APPLIED else ApplyResult.FAILED
                } catch (_: IOException) {
                    ApplyResult.FAILED
                } catch (_: SecurityException) {
                    ApplyResult.FAILED
                } catch (_: IllegalArgumentException) {
                    ApplyResult.FAILED
                }
            }
        } finally {
            writing.unlock()
        }
    }
}
