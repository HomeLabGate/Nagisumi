// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.nearby

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.nearby.ui.LocalContainer
import app.nagisumi.nearby.ui.NearbyNav

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as NearbyApp).container
        handleShare(intent)
        enableEdgeToEdge()
        setContent {
            NagisumiTheme {
                CompositionLocalProvider(LocalContainer provides container) {
                    NearbyNav(container)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }

    /** Files shared into Nearby queue up ready to send. */
    private fun handleShare(intent: Intent?) {
        val uris: List<Uri> = when (intent?.action) {
            Intent.ACTION_SEND ->
                listOfNotNull(intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> emptyList()
        }
        if (uris.isNotEmpty()) {
            (application as NearbyApp).container.nearby.queueUris(uris)
        }
    }

    companion object {
        /** Opens the Nearby screen (transfer notification). */
        const val ACTION_NEARBY = "app.nagisumi.nearby.action.NEARBY"
    }
}
