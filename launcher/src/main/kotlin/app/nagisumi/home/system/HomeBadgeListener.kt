// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.system

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.nagisumi.home.NagisumiApp
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.NotificationBadgeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal data class BadgeSource(val packageName: String, val userSerial: Long)

internal fun Map<BadgeSource, Int>.countFor(key: AppKey): Int =
    get(BadgeSource(key.packageName, key.userId)) ?: 0

/** Keeps only package/profile totals in memory. Never reads titles, text, or extras. */
class HomeBadgeListener : NotificationListenerService() {
    private var enabled = false
    private var settingsJob: Job? = null

    override fun onListenerConnected() {
        settingsJob?.cancel()
        val settings = (application as NagisumiApp).container.settingsRepository.settings
        settingsJob = CoroutineScope(Dispatchers.Main.immediate).launch {
            settings.map { it.notificationBadges != NotificationBadgeMode.OFF }
                .distinctUntilChanged()
                .collect { show ->
                    enabled = show
                    if (show) refresh(currentRanking) else counts.value = emptyMap()
                }
        }
    }

    override fun onListenerDisconnected() {
        settingsJob?.cancel()
        settingsJob = null
        enabled = false
        counts.value = emptyMap()
    }

    override fun onDestroy() {
        onListenerDisconnected()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap) =
        refresh(rankingMap)

    override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: RankingMap) =
        refresh(rankingMap)

    override fun onNotificationRankingUpdate(rankingMap: RankingMap) = refresh(rankingMap)

    private fun refresh(rankings: RankingMap?) {
        if (!enabled) return
        val users = getSystemService(UserManager::class.java) ?: return
        val ranking = Ranking()
        counts.value = runCatching {
            activeNotifications.orEmpty().asSequence()
                .filter { it.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
                .filter { rankings?.getRanking(it.key, ranking) == true && ranking.canShowBadge() }
                .mapNotNull { notification ->
                    val serial = users.getSerialNumberForUser(notification.user)
                    BadgeSource(notification.packageName, serial).takeIf { serial >= 0 }
                }
                .groupingBy { it }.eachCount()
        }.getOrDefault(emptyMap())
    }

    companion object {
        private val counts = MutableStateFlow<Map<BadgeSource, Int>>(emptyMap())
        internal val activeCounts = counts.asStateFlow()

        internal fun hasAccess(context: Context): Boolean =
            context.getSystemService(NotificationManager::class.java)
                ?.isNotificationListenerAccessGranted(component(context)) == true

        internal fun settings() = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

        private fun component(context: Context) = ComponentName(context, HomeBadgeListener::class.java)
    }
}
