// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.music

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.music.ui.MusicRoot

class MainActivity : ComponentActivity() {
    private var externalAudio by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        externalAudio = intent.audioUri()
        val container = (application as MusicApp).container
        container.music.attach()
        setContent {
            NagisumiTheme {
                MusicRoot(container, externalAudio, onCloseExternal = { externalAudio = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        externalAudio = intent.audioUri()
    }

    private fun Intent.audioUri(): Uri? = data?.takeIf {
        action == Intent.ACTION_VIEW && it.scheme == "content"
    }
}
