// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey

/** Picks first-run dock apps by asking the system who handles dial, SMS, web and camera. */
class DefaultAppResolver(context: Context) {
    private val packageManager = context.applicationContext.packageManager

    fun resolve(apps: List<AppEntry>): List<AppKey> = INTENTS
        .mapNotNull { intent -> handlerPackage(intent) }
        .mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg && !it.isWorkProfile } }
        .map { it.key }
        .distinct()

    /** The personal-profile launchable activity from the package that handles alarms. */
    fun clock(apps: List<AppEntry>): AppKey? {
        val pkg = handlerPackage(Intent(AlarmClock.ACTION_SHOW_ALARMS)) ?: return null
        return apps.firstOrNull { it.packageName == pkg && !it.isWorkProfile }?.key
    }

    private fun handlerPackage(intent: Intent): String? {
        val info = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val pkg = info?.activityInfo?.packageName
        // "android" is the chooser: no single default handler exists.
        return pkg?.takeIf { it != "android" }
    }

    private companion object {
        val INTENTS = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://")),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE),
        )
    }
}
