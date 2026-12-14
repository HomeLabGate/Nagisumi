// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    private data class Snapshot(
        val activities: Map<AppKey, LauncherActivityInfo>,
        val users: Map<Long, UserHandle>,
        val packages: PackageVersions,
        val temporarilyUnavailable: Set<ProfilePackage>,
    )

    private val snapshot = MutableStateFlow<Snapshot?>(null)
    private val _packages = MutableStateFlow(PackageVersions())
    internal val packages: StateFlow<PackageVersions> = _packages.asStateFlow()
    internal val ownUserId = userManager.getSerialNumberForUser(android.os.Process.myUserHandle())
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) =
            refresh(listOf(packageName), user, unavailable = false)
        override fun onPackageAdded(packageName: String, user: UserHandle) =
            refresh(listOf(packageName), user, unavailable = false)
        override fun onPackageChanged(packageName: String, user: UserHandle) =
            refresh(listOf(packageName), user)
        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refresh(packageNames.asList(), user, unavailable = false)
        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refresh(packageNames.asList(), user, unavailable = true)
        override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) =
            refresh(packageNames.asList(), user)
        override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) =
            refresh(packageNames.asList(), user)
    }

    private val profiles = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    init {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        appContext.registerReceiver(
            profiles,
            IntentFilter().apply {
                addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
                addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
            },
            Context.RECEIVER_EXPORTED,
        )
        refresh()
    }

    /** Resolves the live activity so icons and launches use the system's own object. */
    fun activityInfo(key: AppKey): LauncherActivityInfo? = snapshot.value?.activities?.get(key)

    /** Starts the app's main activity; false when it vanished or the system refused. */
    fun launch(key: AppKey, sourceBounds: android.graphics.Rect?): Boolean {
        val info = activityInfo(key) ?: return false
        return runCatching {
            launcherApps.startMainActivity(info.componentName, info.user, sourceBounds, null)
        }.isSuccess
    }

    fun showAppInfo(key: AppKey, sourceBounds: android.graphics.Rect?) {
        val info = activityInfo(key) ?: return
        runCatching {
            launcherApps.startAppDetailsActivity(info.componentName, info.user, sourceBounds, null)
        }
    }

    fun isSystemApp(key: AppKey): Boolean {
        val flags = activityInfo(key)?.applicationInfo?.flags ?: return true
        return flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
    }

    /** Up to [limit] dynamic, manifest or pinned shortcuts; empty without host permission. */
    suspend fun shortcuts(key: AppKey, limit: Int): List<android.content.pm.ShortcutInfo> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val info = activityInfo(key) ?: return@withContext emptyList()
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
    fun userHandle(key: AppKey): UserHandle? = activityInfo(key)?.user

    /** A disabled or paused package keeps its pin. Only a missing target can be replaced. */
    internal suspend fun dockAvailability(keys: List<AppKey>): Map<AppKey, DockAvailability> =
        withContext(Dispatchers.IO) {
            val current = snapshot.value ?: return@withContext emptyMap()
            keys.associateWith { key -> dockAvailability(key, current) }
        }

    private fun dockAvailability(key: AppKey, current: Snapshot): DockAvailability {
        val user = current.users[key.userId] ?: return DockAvailability.UNAVAILABLE
        if (runCatching { userManager.isQuietModeEnabled(user) }.getOrDefault(true) ||
            key.profilePackage in current.temporarilyUnavailable
        ) return DockAvailability.UNAVAILABLE
        val info = current.activities[key]
        if (info != null) {
            val app = info.applicationInfo
            return if (!app.enabled || app.flags and ApplicationInfo.FLAG_SUSPENDED != 0) {
                DockAvailability.UNAVAILABLE
            } else DockAvailability.READY
        }

        return try {
            launcherApps.getApplicationInfo(
                key.packageName,
                PackageManager.MATCH_DISABLED_COMPONENTS or
                    PackageManager.MATCH_DISABLED_UNTIL_USED_COMPONENTS,
                user,
            )
            DockAvailability.UNAVAILABLE
        } catch (_: PackageManager.NameNotFoundException) {
            DockAvailability.MISSING
        } catch (_: SecurityException) {
            DockAvailability.UNAVAILABLE
        } catch (_: IllegalStateException) {
            DockAvailability.UNAVAILABLE
        }
    }

    private fun refresh(
        packageNames: List<String> = emptyList(),
        user: UserHandle? = null,
        unavailable: Boolean? = null,
    ) {
        worker.execute { load(packageNames, user, unavailable) }
    }

    fun close() {
        launcherApps.unregisterCallback(callback)
        appContext.unregisterReceiver(profiles)
        worker.shutdown()
    }

    private fun load(packageNames: List<String>, changedUser: UserHandle?, unavailable: Boolean?) {
        val me = android.os.Process.myUserHandle()
        val found = LinkedHashMap<AppKey, LauncherActivityInfo>()
        val entries = ArrayList<AppEntry>()
        val users = userManager.userProfiles.associateBy(userManager::getSerialNumberForUser)
        for ((userId, user) in users) {
            // A profile can lock or be removed in the middle of a package callback.
            val list = runCatching { launcherApps.getActivityList(null, user) }
                .getOrDefault(emptyList())
            for (info in list) {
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
        val previous = snapshot.value
        val changed = changedUser?.let(userManager::getSerialNumberForUser)?.let { id ->
            packageNames.map { ProfilePackage(it, id) }.toSet()
        }.orEmpty()
        val retained = previous?.temporarilyUnavailable.orEmpty().filterTo(mutableSetOf()) {
            it.userId in users
        }
        when (unavailable) {
            true -> retained.addAll(changed)
            false -> retained.removeAll(changed)
            null -> {
                // Profile resume or re-enable need not send a separate "available" callback.
                if (retained.isNotEmpty()) {
                    for (key in found.keys) {
                        val target = key.profilePackage
                        if (changedUser == null || target in changed) retained.remove(target)
                    }
                }
            }
        }
        val versions = (previous?.packages ?: PackageVersions()).advance(changed)
        snapshot.value = Snapshot(found, users, versions, retained)
        // Publish revisions even when labels and components sort to the same list.
        _packages.value = versions
        _apps.value = AppOrdering.sort(entries, Locale.getDefault())
    }
}
