// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.widgets

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle
import android.util.SizeF
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.home.ui.home.WidgetsEmptyState
import app.nagisumi.home.widgets.WidgetController
import app.nagisumi.home.widgets.WidgetHeight
import app.nagisumi.home.widgets.widgetHeight
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Full-width hosted widgets with an optional vertical resize control. */
@Composable
fun WidgetsPage(
    ids: List<Int>,
    controller: WidgetController,
    onAdd: () -> Unit,
    onLongPress: (id: Int, anchor: IntOffset) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ids.isEmpty()) {
        WidgetsEmptyState(onAddWidget = onAdd, modifier = modifier)
        return
    }
    val storedHeights by controller.heights.collectAsState()
    val heights = storedHeights ?: return
    var resizing by rememberSaveable { mutableStateOf<Int?>(null) }
    LazyColumn(
        modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(NgSpace.m),
    ) {
        items(ids, key = { it }) { id ->
            val info = controller.info(id)
            if (info != null) {
                val bounds = widgetBounds(info)
                HostedWidget(
                    id = id,
                    controller = controller,
                    height = bounds.resolve(heights[id]),
                    onLongPress = onLongPress,
                )
                if (bounds.canResize) {
                    Box(Modifier.fillMaxWidth().padding(end = NgSpace.s), Alignment.CenterEnd) {
                        TextButton(onClick = { resizing = id }) {
                            Text(stringResource(R.string.widgets_resize))
                        }
                    }
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(vertical = NgSpace.l), Alignment.Center) {
                GlassPill(stringResource(R.string.widgets_add), selected = false, onClick = onAdd)
            }
        }
    }
    val resizeId = resizing?.takeIf { it in ids }
    val resizeInfo = resizeId?.let(controller::info)
    if (resizeId != null && resizeInfo != null) {
        val bounds = widgetBounds(resizeInfo)
        if (bounds.canResize) {
            ResizeWidgetDialog(
                id = resizeId,
                bounds = bounds,
                height = bounds.resolve(heights[resizeId]),
                onApply = controller::setHeight,
                onDismiss = { resizing = null },
            )
        }
    }
}

@Composable
private fun widgetBounds(info: AppWidgetProviderInfo): WidgetHeight {
    val density = LocalDensity.current.density
    return widgetHeight(
        defaultDp = ceil(info.minHeight / density).toInt(),
        minResizeDp = info.minResizeHeight.takeIf { it in 1..info.minHeight }
            ?.let { ceil(it / density).toInt() },
        maxResizeDp = info.maxResizeHeight.takeIf { it > 0 && it >= info.minHeight }
            ?.let { floor(it / density).toInt() },
        verticalResize = (info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL) != 0,
    )
}

@Composable
private fun HostedWidget(
    id: Int,
    controller: WidgetController,
    height: Int,
    onLongPress: (Int, IntOffset) -> Unit,
) {
    AndroidView(
        factory = { context ->
            controller.createView(context, id)?.apply {
                reportSizeChanges()
                setOnLongClickListener { view ->
                    val at = IntArray(2).also(view::getLocationInWindow)
                    onLongPress(id, IntOffset(at[0] + view.width / 2, at[1] + view.height / 2))
                    true
                }
            } ?: View(context)
        },
        modifier = Modifier.fillMaxWidth().height(height.dp),
    )
}

/** Send the actual allocated size; AppWidgetHostView subtracts framework padding itself. */
private fun AppWidgetHostView.reportSizeChanges() {
    var lastSize: SizeF? = null
    addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
        val density = view.resources.displayMetrics.density
        val size = SizeF(view.width / density, view.height / density)
        if (size.width > 0f && size.height > 0f && size != lastSize) {
            lastSize = size
            updateAppWidgetSize(Bundle(), listOf(size))
        }
    }
}

@Composable
private fun ResizeWidgetDialog(
    id: Int,
    bounds: WidgetHeight,
    height: Int,
    onApply: suspend (Int, Int?) -> Boolean,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable(id) { mutableStateOf(height) }
    var saving by remember(id) { mutableStateOf(false) }
    var failed by rememberSaveable(id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val step = NgSpace.xxl.value.toInt()
    val chosen = bounds.resolve(selected)
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.widgets_resize)) },
        text = {
            Column {
                val percent = (chosen.toFloat() / bounds.original * 100).roundToInt()
                Text(stringResource(R.string.widgets_resize_percent, percent))
                Row(horizontalArrangement = Arrangement.spacedBy(NgSpace.xs)) {
                    TextButton(
                        enabled = !saving && chosen > bounds.minimum,
                        onClick = { selected = bounds.resolve(chosen - step) },
                    ) { Text(stringResource(R.string.widgets_resize_smaller)) }
                    TextButton(
                        enabled = !saving && chosen < bounds.maximum,
                        onClick = { selected = bounds.resolve(chosen + step) },
                    ) { Text(stringResource(R.string.widgets_resize_taller)) }
                }
                TextButton(
                    enabled = !saving && chosen != bounds.original,
                    onClick = { selected = bounds.original },
                ) { Text(stringResource(R.string.widgets_resize_original)) }
                if (failed) Text(stringResource(R.string.widgets_resize_failed))
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = {
                    saving = true
                    failed = false
                    scope.launch {
                        val saved = onApply(id, chosen.takeUnless { it == bounds.original })
                        if (saved) onDismiss() else failed = true
                        saving = false
                    }
                },
            ) { Text(stringResource(R.string.widgets_resize_apply)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
