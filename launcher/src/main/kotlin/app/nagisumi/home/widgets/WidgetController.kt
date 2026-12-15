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

/** Owns the AppWidgetHost and the add-widget handshake (bind, configure, commit). */
class WidgetController(context: Context, private val onCommitted: (Int) -> Unit) {
    private val appContext = context.applicationContext
    val manager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    private val host = AppWidgetHost(appContext, HOST_ID)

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

    fun delete(id: Int) = host.deleteAppWidgetId(id)

    /**
     * Starts adding [provider]. Returns the bind-permission intent when the system must ask the
     * user first (launch it for a result, then call [onBindResult]); null when it moved on.
     */
    fun begin(activity: Activity, provider: AppWidgetProviderInfo): Intent? {
        // A result from an older permission/configuration screen must not bind a newer ID.
        if (pendingId != AppWidgetManager.INVALID_APPWIDGET_ID) return null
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
        val bound = info(id)
        if (bound == null) {
            discardPending()
            return
        }
        if (bound.configure == null) {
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
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        if (info(id) != null) onCommitted(id) else delete(id)
    }

    private fun discardPending() {
        if (pendingId != AppWidgetManager.INVALID_APPWIDGET_ID) delete(pendingId)
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    companion object {
        const val HOST_ID = 1024
        const val REQUEST_CONFIGURE = 2024
    }
}
