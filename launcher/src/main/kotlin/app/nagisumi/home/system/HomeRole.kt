// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.system

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** Whether Nagisumi is the default home app, and how to ask for that. */
object HomeRole {
    fun isHeld(context: Context): Boolean {
        val roles = context.getSystemService(RoleManager::class.java) ?: return false
        return roles.isRoleAvailable(RoleManager.ROLE_HOME) &&
            roles.isRoleHeld(RoleManager.ROLE_HOME)
    }

    /** The system role dialog when available, else the home settings page. */
    fun requestIntent(context: Context): Intent {
        val roles = context.getSystemService(RoleManager::class.java)
        return if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
            roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }
    }
}
