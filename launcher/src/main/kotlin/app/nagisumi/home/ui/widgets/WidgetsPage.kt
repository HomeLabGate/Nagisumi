// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.widgets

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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

private val MIN_WIDGET_HEIGHT = 48.dp

/** Vertical column of hosted widgets; long-press one to be asked to remove it. */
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
    LazyColumn(
        modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(NgSpace.m),
    ) {
        items(ids, key = { it }) { id -> HostedWidget(id, controller, onLongPress) }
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
) {
    val info = controller.info(id) ?: return
    val density = LocalDensity.current
    // minHeight is in pixels; the host view stretches to the full width.
    val height = with(density) { info.minHeight.toDp() }.coerceAtLeast(MIN_WIDGET_HEIGHT)
    val context = LocalContext.current
    AndroidView(
        factory = {
            controller.createView(context, id)?.apply {
                setOnLongClickListener { view ->
                    val at = IntArray(2).also(view::getLocationInWindow)
                    onLongPress(id, IntOffset(at[0] + view.width / 2, at[1] + view.height / 2))
                    true
                }
            } ?: View(context)
        },
        modifier = Modifier.fillMaxWidth().height(height),
    )
}
