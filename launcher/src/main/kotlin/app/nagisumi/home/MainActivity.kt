// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.nagisumi.core.common.SafeLog
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.home.widgets.WidgetController
import app.nagisumi.home.ui.AppNav
import app.nagisumi.home.ui.home.HomeViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: HomeViewModel by viewModels()

    private var entryRequest by mutableStateOf<LauncherEntryRequest?>(null)
    private var entryNumber = 0L

    private fun receiveEntry(intent: Intent) {
        val entry = launcherEntry(
            action = intent.action,
            hasHomeCategory = intent.hasCategory(Intent.CATEGORY_HOME),
            route = intent.getStringExtra(EXTRA_OPEN_ROUTE),
        ) ?: return
        // Repeated, identical HOME or Voice intents are still distinct requests.
        entryRequest = LauncherEntryRequest(++entryNumber, entry)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveEntry(intent)
    }

    private fun openAlarms() {
        // Some ROMs have no alarm app; ignoring keeps the clock tap harmless.
        runCatching { startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
    }

    private fun openAlarmCard() {
        try {
            startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            return
        } catch (_: SecurityException) {
            // Some vendor activities reject the explicit alarm intent even with SET_ALARM.
        } catch (_: ActivityNotFoundException) {
            // Fall through to the clock package's ordinary launcher activity.
        }

        val container = (application as NagisumiApp).container
        val clockKey = container.defaultApps.clock(container.appRepository.apps.value)
        if (clockKey == null || !container.appRepository.launch(clockKey, null)) {
            SafeLog.w("AlarmCard") { "Unable to open alarms or the default clock app" }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as NagisumiApp).container.widgets.startListening()
    }

    override fun onStop() {
        (application as NagisumiApp).container.widgets.stopListening()
        super.onStop()
    }

    @Deprecated("The widget host reports configure results through this callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == WidgetController.REQUEST_CONFIGURE) {
            (application as NagisumiApp).container.widgets
                .onConfigureResult(resultCode == RESULT_OK)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Recreation restores navigation; it is not a fresh Home or Voice invocation.
        if (savedInstanceState == null) intent?.let(::receiveEntry)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Home stays put; the drawer task will close its sheet here first.
                }
            },
        )
        setContent {
            NagisumiTheme {
                AppNav(
                    viewModel = viewModel,
                    onClockClick = ::openAlarms,
                    onAlarmClick = ::openAlarmCard,
                    entryRequest = entryRequest,
                    onEntryHandled = { if (entryRequest == it) entryRequest = null },
                )
            }
        }
    }
}

private const val EXTRA_OPEN_ROUTE = "app.nagisumi.extra.OPEN_ROUTE"
