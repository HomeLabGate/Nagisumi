// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.widgetHeightStore by preferencesDataStore(name = "widget_heights")

/** Owns the AppWidgetHost and the add-widget handshake (bind, configure, commit). */
class WidgetController(
    context: Context,
    private val scope: CoroutineScope,
    private val onCommitted: (Int) -> Unit,
) {
    private val appContext = context.applicationContext
    val manager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    private val host = AppWidgetHost(appContext, HOST_ID)
    private val heightStore = appContext.widgetHeightStore

    // Android widget IDs are device-local; dimensions are not part of the portable backup.
    val heights: StateFlow<Map<Int, Int>?> = heightStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            prefs.asMap().mapNotNull { (key, value) ->
                val id = key.name.toIntOrNull()
                if (id != null && value is Int) id to value else null
            }.toMap()
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun setHeight(id: Int, heightDp: Int?): Boolean {
        if (info(id) == null) return false
        return try {
            heightStore.edit {
                val key = intPreferencesKey(id.toString())
                if (heightDp == null) it.remove(key) else it[key] = heightDp
            }
            true
        } catch (_: IOException) {
            false
        }
    }

    /** Id waiting for the user to approve binding or finish configuring. */
    private var pendingId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    fun startListening() = host.startListening()

    fun stopListening() = runCatching { host.stopListening() }

    fun installedProviders(): List<AppWidgetProviderInfo> = manager.installedProviders

    fun info(id: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(id)

    fun createView(context: Context, id: Int): AppWidgetHostView? {
        val info = info(id) ?: return null
        return host.createView(context, id, info)
    }

    fun delete(id: Int) {
        host.deleteAppWidgetId(id)
        scope.launch {
            try {
                heightStore.edit { it.remove(intPreferencesKey(id.toString())) }
            } catch (_: IOException) {
                // Deletion of the framework-owned widget has already succeeded.
            }
        }
    }

    /**
     * Starts adding [provider]. Returns the bind-permission intent when the system must ask the
     * user first (launch it for a result, then call [onBindResult]); null when it moved on.
     */
    fun begin(activity: Activity, provider: AppWidgetProviderInfo): Intent? {
        val id = host.allocateAppWidgetId()
        pendingId = id
        if (manager.bindAppWidgetIdIfAllowed(id, provider.provider)) {
            afterBind(activity)
            return null
        }
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
    }

    fun onBindResult(activity: Activity, ok: Boolean) {
        if (ok) afterBind(activity) else discardPending()
    }

    /** Result of the widget's own configure screen, forwarded from the activity. */
    fun onConfigureResult(ok: Boolean) {
        if (ok) commitPending() else discardPending()
    }

    private fun afterBind(activity: Activity) {
        val id = pendingId
        val needsConfigure = info(id)?.configure != null
        if (!needsConfigure) {
            commitPending()
            return
        }
        // The host starts the configure screen itself: many widgets are not exported.
        runCatching {
            host.startAppWidgetConfigureActivityForResult(activity, id, 0, REQUEST_CONFIGURE, null)
        }.onFailure { discardPending() }
    }

    private fun commitPending() {
        val id = pendingId
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) onCommitted(id)
    }

    private fun discardPending() {
        if (pendingId != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteAppWidgetId(pendingId)
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    companion object {
        const val HOST_ID = 1024
        const val REQUEST_CONFIGURE = 2024
    }
}
