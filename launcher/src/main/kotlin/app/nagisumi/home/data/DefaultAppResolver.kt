// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.DocumentsContract
import android.provider.MediaStore
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.AppRole
import app.nagisumi.launcher.core.RolePreference

/** One package that could serve a role, with the label to show for it. */
data class RoleCandidate(val packageName: String, val label: String)

/** The resolved package for a role plus every installed handler to pick from. */
data class RoleChoice(
    val role: AppRole,
    val chosen: String?,
    val candidates: List<RoleCandidate>,
)

/**
 * Picks first-run dock apps by asking the system who handles dial, SMS, web
 * and camera, and resolves each suite role to the Nagisumi app when
 * installed, else the best system handler (ARCHITECTURE section 5).
 */
class DefaultAppResolver(context: Context) {
    private val packageManager = context.applicationContext.packageManager

    /**
     * First-run dock: Phone, Messages, then Nagisumi Files and Music when
     * installed, falling back to the browser and camera in their slots.
     */
    fun resolve(
        apps: List<AppEntry>,
        userChoices: Map<AppRole, String> = emptyMap(),
    ): List<AppKey> = listOfNotNull(
        handlerEntry(Intent(Intent.ACTION_DIAL), apps),
        handlerEntry(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")), apps),
        suiteEntry(AppRole.FILES, userChoices, apps)
            ?: handlerEntry(Intent(Intent.ACTION_VIEW, Uri.parse("https://")), apps),
        suiteEntry(AppRole.MUSIC, userChoices, apps)
            ?: handlerEntry(Intent(MediaStore.ACTION_IMAGE_CAPTURE), apps),
    ).map { it.key }.distinct()

    private fun handlerEntry(intent: Intent, apps: List<AppEntry>): AppEntry? =
        handlerPackage(intent)?.let { pkg ->
            apps.firstOrNull { it.packageName == pkg && !it.isWorkProfile }
        }

    /** The suite app serving [role], or null when only a system app serves it. */
    private fun suiteEntry(
        role: AppRole,
        userChoices: Map<AppRole, String>,
        apps: List<AppEntry>,
    ): AppEntry? {
        val chosen = forRole(role, userChoices[role]) ?: return null
        if (chosen != role.suiteId && chosen != role.suiteDebugId) return null
        return apps.firstOrNull { it.packageName == chosen && !it.isWorkProfile }
    }

    /** The personal-profile launchable activity from the package that handles alarms. */
    fun clock(apps: List<AppEntry>): AppKey? {
        val pkg = handlerPackage(Intent(AlarmClock.ACTION_SHOW_ALARMS)) ?: return null
        return apps.firstOrNull { it.packageName == pkg && !it.isWorkProfile }?.key
    }

    /** The package serving [role], honouring the user's pick when they made one. */
    fun forRole(role: AppRole, userChoice: String?): String? =
        choice(role, userChoice, installedPackages()).chosen

    /** Every role resolved at once, for the Settings list. */
    fun roleChoices(userChoices: Map<AppRole, String>): List<RoleChoice> {
        val installed = installedPackages()
        return AppRole.entries.map { role -> choice(role, userChoices[role], installed) }
    }

    private fun choice(role: AppRole, userChoice: String?, installed: Set<String>): RoleChoice {
        val handlers = systemCandidates(role)
        // A reported handler is installed by definition, even without a
        // launcher entry (the system Files app is the usual case).
        val present = installed + handlers
        val chosen = RolePreference.choose(role, present, handlers, userChoice)
        // The picker offers the suite builds first, then the system handlers,
        // keeping only packages that are actually installed.
        val offered = (listOf(role.suiteId, role.suiteDebugId) + handlers)
            .distinct()
            .filter { it in present }
            .map { pkg -> RoleCandidate(pkg, labelOf(pkg)) }
        return RoleChoice(role, chosen, offered)
    }

    /**
     * Packages that can serve [role], best first: the system's current
     * default handler, then every other handler PackageManager reports.
     */
    private fun systemCandidates(role: AppRole): List<String> {
        val found = mutableListOf<String>()
        for (intent in roleIntents(role)) {
            handlerPackage(intent)?.let { found += it }
            val matches = runCatching {
                packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            }.getOrDefault(emptyList())
            found += matches.map { it.activityInfo.packageName }
        }
        if (role == AppRole.FILES) {
            found += SYSTEM_FILES_PACKAGES.filter { isInstalled(it) }
        }
        // "android" is the chooser, never a real handler; our own launcher
        // must not offer itself as a suite role either.
        return found.distinct().filter { it != "android" && !it.startsWith(LAUNCHER_ID) }
    }

    private fun roleIntents(role: AppRole): List<Intent> = when (role) {
        AppRole.FILES -> listOf(
            Intent(Intent.ACTION_VIEW).setDataAndType(
                DocumentsContract.buildRootsUri("com.android.externalstorage.documents"),
                DocumentsContract.Root.MIME_TYPE_ITEM,
            ),
            Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                .addCategory(Intent.CATEGORY_OPENABLE),
        )
        AppRole.MUSIC -> listOf(viewType("audio/*"))
        AppRole.GALLERY -> listOf(viewType("image/*"))
        AppRole.PLAYER -> listOf(viewType("video/*"))
        AppRole.NOTES -> listOf(viewType("text/markdown"), viewType("text/plain"))
        AppRole.OFFICE -> listOf(viewType("application/pdf"))
        AppRole.FEED -> listOf(viewType("application/rss+xml"))
        AppRole.NEARBY -> listOf(
            Intent(Intent.ACTION_SEND).setType("*/*"),
        )
    }

    private fun viewType(mime: String): Intent =
        Intent(Intent.ACTION_VIEW).setType(mime).addCategory(Intent.CATEGORY_DEFAULT)

    /** Launchable packages plus the suite builds, which need no launcher entry check. */
    private fun installedPackages(): Set<String> {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = runCatching {
            packageManager.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList()).map { it.activityInfo.packageName }.toMutableSet()
        for (role in AppRole.entries) {
            for (id in listOf(role.suiteId, role.suiteDebugId)) {
                if (isInstalled(id)) found += id
            }
        }
        return found
    }

    private fun isInstalled(packageName: String): Boolean = runCatching {
        packageManager.getPackageInfo(packageName, 0)
    }.isSuccess

    private fun labelOf(packageName: String): String = runCatching {
        packageManager.getApplicationLabel(
            packageManager.getApplicationInfo(packageName, 0),
        ).toString()
    }.getOrDefault(packageName)

    private fun handlerPackage(intent: Intent): String? {
        val info = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val pkg = info?.activityInfo?.packageName
        // "android" is the chooser: no single default handler exists.
        return pkg?.takeIf { it != "android" }
    }

    private companion object {
        const val LAUNCHER_ID = "app.nagisumi.home"

        /** Known system file managers, for when no intent query surfaces them. */
        val SYSTEM_FILES_PACKAGES = listOf(
            "com.google.android.documentsui",
            "com.android.documentsui",
            "com.sec.android.app.myfiles",
        )

    }
}
