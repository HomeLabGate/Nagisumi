// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.system

import android.content.Context

/** Pulls down the notification shade; needs EXPAND_STATUS_BAR in the manifest. */
object StatusBar {
    /**
     * StatusBarManager.expandNotificationsPanel is hidden API, so it is reached by reflection.
     * Any failure (blocked API, missing service) is ignored: the gesture just does nothing.
     */
    fun expandNotifications(context: Context): Boolean = runCatching {
        val service = context.getSystemService("statusbar")
        Class.forName("android.app.StatusBarManager")
            .getMethod("expandNotificationsPanel")
            .invoke(service)
        true
    }.getOrDefault(false)
}
