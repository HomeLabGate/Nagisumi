// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.AppOrdering
import java.util.Locale
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Launchable apps from every user profile, kept current by [LauncherApps.Callback]. */
class AppRepository(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)

    // One thread keeps refreshes ordered; PackageManager queries must stay off the main thread.
    private val worker = Executors.newSingleThreadExecutor()
    private val activities = MutableStateFlow<Map<AppKey, LauncherActivityInfo>>(emptyMap())
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refresh()
        override fun onPackageAdded(packageName: String, user: UserHandle) = refresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refresh()
        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refresh()
        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refresh()
    }

    init {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        refresh()
    }

    /** Resolves the live activity so icons and launches use the system's own object. */
    fun activityInfo(key: AppKey): LauncherActivityInfo? = activities.value[key]

    /** Starts the app's main activity; false when it vanished or the system refused. */
    fun launch(key: AppKey, sourceBounds: android.graphics.Rect?): Boolean {
        val info = activities.value[key] ?: return false
        return runCatching {
            launcherApps.startMainActivity(info.componentName, info.user, sourceBounds, null)
        }.isSuccess
    }

    fun showAppInfo(key: AppKey, sourceBounds: android.graphics.Rect?) {
        val info = activities.value[key] ?: return
        runCatching {
            launcherApps.startAppDetailsActivity(info.componentName, info.user, sourceBounds, null)
        }
    }

    fun isSystemApp(key: AppKey): Boolean {
        val flags = activities.value[key]?.applicationInfo?.flags ?: return true
        return flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
    }

    /** Up to [limit] dynamic, manifest or pinned shortcuts; empty without host permission. */
    suspend fun shortcuts(key: AppKey, limit: Int): List<android.content.pm.ShortcutInfo> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val info = activities.value[key] ?: return@withContext emptyList()
            if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
            val query = LauncherApps.ShortcutQuery()
                .setPackage(key.packageName)
                .setActivity(info.componentName)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            runCatching { launcherApps.getShortcuts(query, info.user) }
                .getOrNull().orEmpty().filter { it.isEnabled }.take(limit)
        }

    fun startShortcut(
        shortcut: android.content.pm.ShortcutInfo,
        sourceBounds: android.graphics.Rect?,
    ) {
        runCatching {
            launcherApps.startShortcut(shortcut, sourceBounds, null)
        }
    }

    /** The profile owning [key], needed for the uninstall intent of work-profile apps. */
    fun userHandle(key: AppKey): UserHandle? = activities.value[key]?.user

    fun refresh() {
        worker.execute { load() }
    }

    fun close() {
        launcherApps.unregisterCallback(callback)
        worker.shutdown()
    }

    private fun load() {
        val me = android.os.Process.myUserHandle()
        val found = LinkedHashMap<AppKey, LauncherActivityInfo>()
        val entries = ArrayList<AppEntry>()
        for (user in userManager.userProfiles) {
            val userId = userManager.getSerialNumberForUser(user)
            for (info in launcherApps.getActivityList(null, user)) {
                val component = info.componentName
                val key = runCatching {
                    AppKey(component.packageName, component.className, userId)
                }.getOrNull() ?: continue
                found[key] = info
                entries += AppEntry(
                    key = key,
                    label = info.label.toString(),
                    packageName = key.packageName,
                    activityName = key.activityName,
                    userId = userId,
                    isWorkProfile = user != me,
                )
            }
        }
        activities.value = found
        _apps.value = AppOrdering.sort(entries, Locale.getDefault())
    }
}
