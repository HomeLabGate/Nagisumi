// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.widgets

import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle
import android.util.SizeF
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.home.ui.home.WidgetsEmptyState
import app.nagisumi.home.widgets.WidgetController
import app.nagisumi.launcher.core.WidgetHeightBounds
import app.nagisumi.launcher.core.widgetHeightBounds

private val MIN_WIDGET_HEIGHT = 48.dp

/** Vertical column of hosted widgets; long-press one to be asked to remove it. */
@Composable
fun WidgetsPage(
    ids: List<Int>,
    controller: WidgetController,
    onAdd: () -> Unit,
    onLongPress: (id: Int, anchor: IntOffset) -> Unit,
    modifier: Modifier = Modifier,
    heights: Map<Int, Int> = emptyMap(),
) {
    if (ids.isEmpty()) {
        WidgetsEmptyState(onAddWidget = onAdd, modifier = modifier)
        return
    }
    LazyColumn(
        modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(NgSpace.m),
    ) {
        items(ids, key = { it }) { id -> HostedWidget(id, controller, onLongPress, heights[id]) }
        item {
            Box(Modifier.fillMaxWidth().padding(vertical = NgSpace.l), Alignment.Center) {
                GlassPill(stringResource(R.string.widgets_add), selected = false, onClick = onAdd)
            }
        }
    }
}

@Composable
private fun HostedWidget(
    id: Int,
    controller: WidgetController,
    onLongPress: (Int, IntOffset) -> Unit,
    heightDp: Int?,
) {
    val info = controller.info(id) ?: return
    val density = LocalDensity.current
    // minHeight is in pixels; the host view stretches to the full width.
    val height = info.verticalBounds(density.density)?.clamp(heightDp)?.dp
        ?: with(density) { info.minHeight.toDp() }.coerceAtLeast(MIN_WIDGET_HEIGHT)
    val context = LocalContext.current
    val action by rememberUpdatedState(onLongPress)
    val providerName = remember(info.provider, context) {
        runCatching { info.loadLabel(context.packageManager) }.getOrNull()
    } ?: stringResource(R.string.menu_widgets)
    val options = stringResource(R.string.widget_options)
    var anchor by remember(id) { mutableStateOf(IntOffset.Zero) }
    Box(
         Modifier.fillMaxWidth().height(height)
            .onGloballyPositioned {
                val center = it.boundsInWindow().center
                anchor = IntOffset(center.x.toInt(), center.y.toInt())
            }
            .semantics {
                contentDescription = providerName
                onLongClick(label = options) { action(id, anchor); true }
            },
    ) {
        AndroidView(
            factory = {
                controller.createView(context, id)?.apply {
                    addOnLayoutChangeListener { view, l, t, r, b, oldL, oldT, oldR, oldB ->
                        val width = r - l
                        val height = b - t
                        if (width > 0 && height > 0 && (width != oldR - oldL || height != oldB - oldT)) {
                            val scale = view.resources.displayMetrics.density
                            val sizes = listOf(SizeF(width / scale, height / scale))
                            runCatching { updateAppWidgetSize(Bundle(), sizes) }
                        }
                    }
                    setOnLongClickListener { view ->
                        val at = IntArray(2).also(view::getLocationInWindow)
                        action(id, IntOffset(at[0] + view.width / 2, at[1] + view.height / 2))
                        true
                    }
                } ?: View(context)
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}


internal fun AppWidgetProviderInfo.verticalBounds(density: Float): WidgetHeightBounds? =
    widgetHeightBounds(
        verticalResize = resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0,
        defaultPx = minHeight,
        minimumPx = minResizeHeight,
        maximumPx = maxResizeHeight,
        density = density,
    )
