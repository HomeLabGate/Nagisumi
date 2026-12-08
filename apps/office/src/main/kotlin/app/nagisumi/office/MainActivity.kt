// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office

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
import app.nagisumi.office.ui.OfficeNav

internal class OfficeOpenRequest(val uri: Uri, val mime: String?, val writable: Boolean)

class MainActivity : ComponentActivity() {
    private var pendingOpen by mutableStateOf<OfficeOpenRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleViewIntent(intent)
        val office = (application as OfficeApp).container.office
        enableEdgeToEdge()
        setContent {
            NagisumiTheme {
                OfficeNav(office, pendingOpen) { pendingOpen = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        if (uri.scheme != "content" && uri.scheme != "file") return
        pendingOpen = OfficeOpenRequest(
            uri,
            intent.type,
            intent.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0,
        )
    }
}
