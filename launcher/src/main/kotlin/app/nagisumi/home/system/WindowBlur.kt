// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.system

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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

/** Blurs the wallpaper behind the window by up to 40 px as [fraction] goes from 0 to 1. */
@Composable
fun WindowBlurEffect(enabled: Boolean, fraction: () -> Float) {
    val window = LocalView.current.context.findActivity()?.window
    LaunchedEffect(window, enabled) {
        if (window == null) return@LaunchedEffect
        if (!enabled) {
            apply(window, 0)
            return@LaunchedEffect
        }
        snapshotFlow { (fraction() * MAX_BLUR_RADIUS_PX).toInt() }.collect { apply(window, it) }
    }
}

private fun apply(window: android.view.Window, radius: Int) {
    val attributes = window.attributes
    if (attributes.blurBehindRadius == radius) return
    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    attributes.blurBehindRadius = radius
    window.attributes = attributes
}
