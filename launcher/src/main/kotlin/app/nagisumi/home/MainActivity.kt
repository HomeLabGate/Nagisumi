// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.home.ui.home.HomeScreen
import app.nagisumi.home.ui.home.HomeViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: HomeViewModel by viewModels()

    private fun openAlarms() {
        // Some ROMs have no alarm app; ignoring keeps the clock tap harmless.
        runCatching { startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                val clock by viewModel.clock.collectAsStateWithLifecycle()
                HomeScreen(clock = clock, onClockClick = ::openAlarms)
            }
        }
    }
}
