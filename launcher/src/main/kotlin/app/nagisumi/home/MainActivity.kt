// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.core.design.theme.NgColors

class MainActivity : ComponentActivity() {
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
                val apps by (application as NagisumiApp).container.appRepository.apps
                    .collectAsStateWithLifecycle()
                HomePlaceholder(appCount = apps.size)
            }
        }
    }
}

@Composable
private fun HomePlaceholder(appCount: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NgColors.HomeScrimTop, NgColors.HomeScrimBottom),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LargeTitle(title = stringResource(R.string.app_name))
            // Temporary debug readout for the owner check; removed when the drawer lands.
            BasicText(
                text = stringResource(R.string.debug_app_count, appCount),
                style = TextStyle(color = NgColors.TextSecondary),
            )
        }
    }
}
