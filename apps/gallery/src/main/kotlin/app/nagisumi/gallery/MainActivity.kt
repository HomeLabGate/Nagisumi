// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.gallery.ui.GalleryNav

class MainActivity : ComponentActivity() {
    private var image by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openImage(intent)
        else image = savedInstanceState.getString(IMAGE_STATE)?.let(Uri::parse)
        val container = (application as GalleryApp).container
        enableEdgeToEdge()
        setContent {
            NagisumiTheme {
                // GlassScreen and the photo viewer paint their backgrounds without a
                // Material Surface. Give their unstyled text and icons a visible foreground.
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurface,
                ) {
                    GalleryNav(container, image) { image = null }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(IMAGE_STATE, image?.toString())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openImage(intent)
    }

    private companion object {
        const val IMAGE_STATE = "gallery.externalImage"
    }

    private fun openImage(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) {
            image = intent.data?.takeIf { it.scheme == "content" || it.scheme == "file" }
        }
    }
}
