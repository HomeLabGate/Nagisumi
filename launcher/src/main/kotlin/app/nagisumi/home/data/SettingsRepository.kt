// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.nagisumi.launcher.core.LauncherSettings
import app.nagisumi.launcher.core.LauncherSettingsCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val Context.launcherStore by preferencesDataStore(name = "launcher_settings")

/** Launcher settings stored as one encoded string in Preferences DataStore. */
class SettingsRepository(context: Context, scope: CoroutineScope) {
    private val store = context.applicationContext.launcherStore

    private val _loaded = MutableStateFlow(false)

    /** True once stored settings have been read, so first-run UI never flashes. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val current = MutableStateFlow(LauncherSettings())
    val settings: StateFlow<LauncherSettings> = current.asStateFlow()

    init {
        scope.launch {
            store.data.collect { prefs ->
                current.value = LauncherSettingsCodec.decode(prefs[KEY])
                _loaded.value = true
            }
        }
    }

    /** Edits run inside the DataStore transaction, so concurrent updates cannot lose writes. */
    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        store.edit { prefs ->
            val next = transform(LauncherSettingsCodec.decode(prefs[KEY]))
            prefs[KEY] = LauncherSettingsCodec.encode(next)
        }
    }

    private companion object {
        val KEY = stringPreferencesKey("settings_json")
    }
}
