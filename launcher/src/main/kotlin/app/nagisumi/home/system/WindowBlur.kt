// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.system

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import java.util.function.Consumer

private const val MAX_BLUR_RADIUS_PX = 40

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/** Tracks the system's cross-window blur switch (off in battery saver or by the user). */
@Composable
fun rememberCrossWindowBlurEnabled(): Boolean {
    val view = LocalView.current
    val windowManager = remember(view) { view.context.findActivity()?.windowManager }
    var enabled by remember(windowManager) {
        mutableStateOf(windowManager?.isCrossWindowBlurEnabled == true)
    }
    DisposableEffect(windowManager) {
        val listener = Consumer<Boolean> { enabled = it }
        windowManager?.addCrossWindowBlurEnabledListener(
            ContextCompat.getMainExecutor(view.context),
            listener,
        )
        onDispose { windowManager?.removeCrossWindowBlurEnabledListener(listener) }
    }
    return enabled
}

/** Set wallpaper blur only at the drawer's settled open/closed boundaries. */
@Composable
fun WindowBlurEffect(enabled: Boolean) {
    val view = LocalView.current
    val window = remember(view) { view.context.findActivity()?.window }
    DisposableEffect(window, enabled) {
        if (enabled && window != null) {
            apply(window, MAX_BLUR_RADIUS_PX)
        }
        onDispose {
            if (enabled && window != null) apply(window, 0)
        }
    }
}

private fun apply(window: android.view.Window, radius: Int) {
    val attributes = window.attributes
    val blur = WindowManager.LayoutParams.FLAG_BLUR_BEHIND
    val flags = if (radius == 0) attributes.flags and blur.inv() else attributes.flags or blur
    if (attributes.blurBehindRadius == radius && attributes.flags == flags) return
    attributes.flags = flags
    attributes.blurBehindRadius = radius
    window.attributes = attributes
}
