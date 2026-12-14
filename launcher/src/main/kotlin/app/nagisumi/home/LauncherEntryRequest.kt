// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.content.Intent
import app.nagisumi.home.ui.Routes

internal enum class LauncherEntry { Desktop, Voice }

internal data class LauncherEntryRequest(val number: Long, val entry: LauncherEntry)

internal fun launcherEntry(
    action: String?,
    hasHomeCategory: Boolean,
    route: String?,
): LauncherEntry? = when {
    action == Intent.ACTION_MAIN && hasHomeCategory -> LauncherEntry.Desktop
    route == Routes.VOICE -> LauncherEntry.Voice
    else -> null
}
