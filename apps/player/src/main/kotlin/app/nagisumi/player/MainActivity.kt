// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.player.ui.LocalContainer
import app.nagisumi.player.ui.PlayerNav

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as PlayerApp).container
        enableEdgeToEdge()
        setContent {
            NagisumiTheme {
                CompositionLocalProvider(LocalContainer provides container) {
                    PlayerNav(container)
                }
            }
        }
    }
}
