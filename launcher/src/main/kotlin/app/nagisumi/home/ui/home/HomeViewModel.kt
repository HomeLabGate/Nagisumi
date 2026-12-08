// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.nagisumi.home.NagisumiApp
import app.nagisumi.home.system.GlanceState
import app.nagisumi.home.system.glanceFlow
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppRole
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.BackupError
import app.nagisumi.launcher.core.LauncherSettings
import app.nagisumi.launcher.core.Outcome
import app.nagisumi.launcher.core.SettingsBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Already-formatted clock lines, so the screen stays stateless and locale-free. */
data class ClockState(val time: String, val date: String)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as NagisumiApp).container
    val iconLoader = container.iconLoader
    val settings: StateFlow<LauncherSettings> = container.settingsRepository.settings

    /** False until stored settings load; gates the once-only onboarding. */
    val settingsLoaded: StateFlow<Boolean> = container.settingsRepository.loaded

    /** Drawer apps: hidden ones removed and user renames applied, so search sees them too. */
    val visibleApps: StateFlow<List<AppEntry>> = combine(
        container.appRepository.apps,
        container.settingsRepository.settings,
    ) { apps, settings ->
        apps.filter { it.key !in settings.hidden }
            .map { it.copy(label = settings.displayLabel(it)) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // First run: place default apps once the list is known. The transform re-checks the
        // stored flag, so the not-yet-loaded initial settings value cannot cause a refill.
        viewModelScope.launch {
            val apps = container.appRepository.apps.first { it.isNotEmpty() }
            val defaults = container.defaultApps.resolve(
                apps,
                settings.value.defaultApps,
            )
            container.settingsRepository.update { it.withDefaultDock(defaults) }
        }
    }

    /** Resolved package per role, so drawer search can rank defaults first. */
    val roleDefaults: StateFlow<Map<AppRole, String>> = combine(
        container.appRepository.apps,
        container.settingsRepository.settings,
    ) { _, settings ->
        AppRole.entries.mapNotNull { role ->
            container.defaultApps.forRole(role, settings.defaultApps[role])
                ?.let { role to it }
        }.toMap()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Hidden apps, shown on the Hidden apps screen so they can be restored. */
    val hiddenApps: StateFlow<List<AppEntry>> = combine(
        container.appRepository.apps,
        container.settingsRepository.settings,
    ) { apps, settings ->
        apps.filter { it.key in settings.hidden }
            .map { it.copy(label = settings.displayLabel(it)) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The system label, ignoring any rename. */
    fun originalLabel(key: AppKey): String =
        container.appRepository.apps.value.firstOrNull { it.key == key }?.label ?: key.packageName

    val widgetController = container.widgets

    fun removeWidget(id: Int) {
        widgetController.delete(id)
        edit { it.withWidgetRemoved(id) }
    }

    /** Writes the backup JSON to [uri]; false when the file could not be written. */
    suspend fun exportSettings(uri: android.net.Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val text = SettingsBackup.export(settings.value)
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                ?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
        }.getOrDefault(false)
    }

    /** Replaces settings only after the whole file parsed; widgets on this device are kept. */
    suspend fun restoreSettings(uri: android.net.Uri): Outcome<Unit> = withContext(Dispatchers.IO) {
        val text = runCatching {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                // One byte past the limit is enough to know it is too big, without reading it all.
                input.readNBytes(SettingsBackup.MAX_BYTES + 1).toString(Charsets.UTF_8)
            }
        }.getOrNull() ?: return@withContext Outcome.Failure(BackupError.NotJson)
        when (val parsed = SettingsBackup.import(text)) {
            is Outcome.Failure -> parsed
            is Outcome.Success -> {
                container.settingsRepository.update { current ->
                    // Onboarding state is this device's, like widget ids.
                    parsed.value.copy(
                        widgets = current.widgets,
                        onboardingDone = current.onboardingDone,
                    )
                }
                Outcome.Success(Unit)
            }
        }
    }

    private val repo get() = container.appRepository
    private val settingsRepo get() = container.settingsRepository

    fun showAppInfo(key: AppKey, bounds: android.graphics.Rect?) = repo.showAppInfo(key, bounds)
    fun isSystemApp(key: AppKey): Boolean = repo.isSystemApp(key)
    fun userHandle(key: AppKey) = repo.userHandle(key)
    suspend fun shortcuts(key: AppKey) = repo.shortcuts(key, MAX_SHORTCUTS)
    fun startShortcut(
        shortcut: android.content.pm.ShortcutInfo,
        bounds: android.graphics.Rect?,
    ) = repo.startShortcut(shortcut, bounds)

    fun edit(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { settingsRepo.update(transform) }
    }

    fun launch(key: AppKey, bounds: android.graphics.Rect?): Boolean =
        container.appRepository.launch(key, bounds)

    // TIME_TICK fires once a minute and can only be registered dynamically.
    private val ticks = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        getApplication<Application>().registerReceiver(receiver, filter)
        trySend(Unit)
        awaitClose { getApplication<Application>().unregisterReceiver(receiver) }
    }

    val glance: StateFlow<GlanceState> = glanceFlow(application)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GlanceState())

    val clock: StateFlow<ClockState> = ticks
        .map { format(LocalDateTime.now()) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            format(LocalDateTime.now()),
        )

    private fun format(now: LocalDateTime): ClockState {
        val locale = Locale.getDefault()
        val is24 = DateFormat.is24HourFormat(getApplication())
        val timePattern = if (is24) "HH:mm" else "h:mm"
        return ClockState(
            time = now.format(DateTimeFormatter.ofPattern(timePattern, locale)),
            date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)),
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val MAX_SHORTCUTS = 4
    }
}
