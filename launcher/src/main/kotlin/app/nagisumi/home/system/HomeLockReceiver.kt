// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.system

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import app.nagisumi.home.R

/** Requests only Android's force-lock policy, not accessibility or device ownership. */
class HomeLockReceiver : DeviceAdminReceiver()

internal object HomeLock {
    private fun component(context: Context) = ComponentName(context, HomeLockReceiver::class.java)
    private fun manager(context: Context) = context.getSystemService(DevicePolicyManager::class.java)

    fun authorized(context: Context): Boolean =
        manager(context)?.isAdminActive(component(context)) == true

    fun request(context: Context): Intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
            context.getString(R.string.settings_double_tap_lock_summary))

    fun revoke(context: Context) {
        runCatching { manager(context)?.removeActiveAdmin(component(context)) }
    }

    fun lock(context: Context) {
        if (authorized(context)) runCatching { manager(context)?.lockNow() }
    }
}
