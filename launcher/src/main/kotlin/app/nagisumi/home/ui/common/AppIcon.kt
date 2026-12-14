// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagisumi.home.data.IconLoader
import app.nagisumi.launcher.core.AppKey

val AppIconSize = 56.dp

/** Launcher icon loaded off the main thread; empty space until the bitmap arrives. */
@Composable
fun AppIcon(
    key: AppKey,
    loader: IconLoader,
    modifier: Modifier = Modifier,
    size: Dp = AppIconSize,
) {
    val revisions = remember(key, loader) { loader.revisions(key) }
    val revision by revisions.collectAsState(initial = loader.currentRevision(key))
    Box(modifier.size(size)) {
        // Reset the image for a new target or generation rather than showing the old
        // bitmap until the async decode has completed.
        key(key, loader, revision) {
            val bitmap by produceState<ImageBitmap?>(initialValue = null) {
                value = loader.load(key, revision)
            }
            bitmap?.let {
                Image(bitmap = it, contentDescription = null, modifier = Modifier.size(size))
            }
        }
    }
}
