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

    /** Route asked for by another Nagisumi surface (voice IME, task 080). */
    private var initialRoute by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initialRoute = intent.getStringExtra(EXTRA_OPEN_ROUTE)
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
        initialRoute = intent?.getStringExtra(EXTRA_OPEN_ROUTE)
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
                    initialRoute = initialRoute,
                )
            }
        }
    }
}

private const val EXTRA_OPEN_ROUTE = "app.nagisumi.extra.OPEN_ROUTE"
