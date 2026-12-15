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
import app.nagisumi.launcher.core.DockAssignment
import app.nagisumi.launcher.core.DockSurface
import app.nagisumi.home.data.RoleChoice
import app.nagisumi.home.data.DockAvailability
import app.nagisumi.launcher.core.AppOrdering
import app.nagisumi.launcher.core.AppRole
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.BackupError
import app.nagisumi.launcher.core.LauncherSettings
import app.nagisumi.launcher.core.Outcome
import app.nagisumi.launcher.core.SettingsBackup
import app.nagisumi.launcher.core.SimpleAppOrder
import app.nagisumi.launcher.core.simpleHomeGrid
import app.nagisumi.launcher.core.withSimpleHomeFolder
import app.nagisumi.launcher.core.withSimplePageShortcut
import app.nagisumi.launcher.core.withoutSimpleHomeFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.emitAll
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
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

/** Already-formatted clock lines, so the screen stays stateless and locale-free. */
data class ClockState(val time: String, val date: String)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as NagisumiApp).container
    val iconLoader = container.iconLoader
    val settings: StateFlow<LauncherSettings> = container.settingsRepository.settings

    /** False until stored settings load; gates the once-only onboarding. */
    val settingsLoaded: StateFlow<Boolean> = container.settingsRepository.loaded

    // Never expose hidden apps or resolve the dock against placeholder settings.
    private val storedSettings = flow {
        settingsLoaded.first { it }
        emitAll(settings)
    }

    /** Drawer apps: hidden ones removed and user renames applied, so search sees them too. */
    val visibleApps: StateFlow<List<AppEntry>> = combine(
        container.appRepository.apps,
        storedSettings.map { it.hidden to it.renamed }.distinctUntilChanged(),
    ) { apps, (hidden, renamed) ->
        AppOrdering.visible(apps, hidden, renamed, Locale.getDefault())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Share one package snapshot between ranking, the default-app picker and first-run dock.
    // A change to unrelated settings should never start another PackageManager scan.
    val roleChoices: StateFlow<List<RoleChoice>> = combine(
        container.appRepository.apps,
        storedSettings.map { it.defaultApps }.distinctUntilChanged(),
    ) { apps, picks ->
        if (apps.isEmpty()) emptyList() else container.defaultApps.roleChoices(picks)
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roleDefaults: StateFlow<Map<AppRole, String>> = roleChoices.map { choices ->
        choices.mapNotNull { choice -> choice.chosen?.let { choice.role to it } }.toMap()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    init {
        viewModelScope.launch {
            settingsLoaded.first { it }
            if (settings.value.dockInitialized) return@launch
            val choices = roleChoices.first { it.isNotEmpty() }
            val defaults = withContext(Dispatchers.IO) {
                container.defaultApps.resolve(container.appRepository.apps.value, choices)
            }
            container.settingsRepository.update { it.withDefaultDock(defaults) }
        }
    }

    init {
        viewModelScope.launch {
            combine(visibleApps, storedSettings.map { it.simpleHome }.distinctUntilChanged()) {
                entries, simple -> if (simple) entries.map { it.key } else emptyList()
            }.distinctUntilChanged().collect { keys ->
                if (keys.isNotEmpty()) settingsRepo.update { current ->
                    if (current.simpleHome) {
                        current.copy(simpleOrder = SimpleAppOrder.append(current.simpleOrder, keys))
                    } else current
                }
            }
        }
    }

    fun saveSimpleAppOrder(draft: List<AppKey>) {
        edit { current ->
            if (!current.simpleHome) return@edit current
            val keys = current.simpleHomeGrid(visibleApps.value).tiles.map(AppEntry::key)
            current.copy(simpleOrder = SimpleAppOrder.merge(current.simpleOrder, draft, keys))
        }
    }

    fun saveSimpleFolder(
        id: String,
        name: String,
        edited: Set<AppKey>,
        selected: List<AppKey>,
        hide: Set<AppKey>,
    ) {
        edit { current ->
            if (!current.simpleHome) return@edit current
            val pinned = current.dockFor(DockSurface.Simple)
            val eligible = visibleApps.value.map(AppEntry::key)
                .filterNot { it in pinned || it in current.hidden }.toSet()
            val edits = edited.intersect(eligible)
            val updated = current.withSimpleHomeFolder(id, name, edits, selected)
            if (updated == current && current.simpleHomeFolders.none { it.id == id }) {
                return@edit current
            }
            hide.intersect(edits).fold(updated) { result, key -> result.withHidden(key, true) }
        }
    }

    fun dissolveSimpleFolder(id: String) {
        edit { if (it.simpleHome) it.withoutSimpleHomeFolder(id) else it }
    }

    fun setSimplePageShortcut(key: AppKey, show: Boolean) {
        edit { current ->
            if (current.simpleHome && visibleApps.value.any { it.key == key }) {
                current.withSimplePageShortcut(key, show)
            } else current
        }
    }

    /** Hidden apps, shown on the Hidden apps screen so they can be restored. */
    val hiddenApps: StateFlow<List<AppEntry>> = combine(
        container.appRepository.apps,
        container.settingsRepository.settings,
    ) { apps, settings ->
        apps.filter { it.key in settings.hidden }
            .map { it.copy(label = settings.displayLabel(it)) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Uses stored pins, not the filtered drawer list (hidden apps can still be pinned). */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    internal val dockAvailability: StateFlow<Map<AppKey, DockAvailability>> = combine(
        container.appRepository.packages,
        storedSettings.map {
            val simple = if (it.simpleHome) it.dockFor(DockSurface.Simple) else emptyList()
            (it.dock + simple).filterNotNull().distinct()
        }.distinctUntilChanged(),
    ) { _, keys -> keys }
        .mapLatest(container.appRepository::dockAvailability)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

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
                        widgetHeights = current.widgetHeights,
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

    internal suspend fun applyDockAssignment(assignment: DockAssignment): Boolean {
        if (visibleApps.value.none { it.key == assignment.key }) return false
        var applied = false
        settingsRepo.update { current ->
            assignment.applyTo(current).also { applied = it != current }
        }
        return applied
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
