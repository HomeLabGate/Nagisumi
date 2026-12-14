// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.drawer.AppCell
import app.nagisumi.home.ui.widgets.WidgetsPage
import app.nagisumi.home.widgets.WidgetController
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.SimpleHomeDensity

private val PanelTriggerMinHeight = 48.dp

/** Optional app-first layout using the same app data and launch path as the normal drawer. */
@Composable
internal fun SimpleHomeScreen(
    apps: List<AppEntry>,
    showLabels: Boolean,
    density: SimpleHomeDensity,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: (AppEntry, Rect) -> Unit,
    onOpenPanel: () -> Unit,
    banner: (@Composable () -> Unit)?,
) {
    val openPanel by rememberUpdatedState(onOpenPanel)
    Column(
        Modifier
            .fillMaxSize()
            .background(NgColors.HomeScrimBottom)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = NgSpace.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        banner?.invoke()
        LazyVerticalGrid(
            columns = GridCells.Adaptive(density.minCellDp.dp),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(NgSpace.l),
            contentPadding = PaddingValues(vertical = NgSpace.l),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                BasicText(
                    text = stringResource(R.string.simple_home_apps),
                    style = NgType.title.copy(color = NgColors.TextPrimary),
                )
            }
            if (apps.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    BasicText(
                        text = stringResource(R.string.simple_home_empty),
                        style = NgType.body.copy(color = NgColors.TextPrimary),
                    )
                }
            }
            items(apps, key = { it.key.serialize() }) { app ->
                AppCell(app, iconLoader, onLaunch, onLongPress, showLabel = showLabels)
            }
        }
        Column(
            Modifier
                .padding(vertical = NgSpace.s)
                .fillMaxWidth()
                .heightIn(min = PanelTriggerMinHeight)
                .chromeGlass(NgRadius.Pill)
                .clip(NgRadius.Pill)
                // Only the bottom handle opens the panel; swipes in the grid keep scrolling.
                .pointerInput(Unit) {
                    val threshold = NgSpace.xl.toPx()
                    var displacement = 0f
                    detectVerticalDragGestures(
                        onDragStart = { displacement = 0f },
                        onDragEnd = { if (displacement <= -threshold) openPanel() },
                    ) { _, amount -> displacement += amount }
                }
                .clickable(role = Role.Button, onClick = onOpenPanel)
                .padding(NgSpace.m),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                text = stringResource(R.string.simple_home_quick_panel),
                style = NgType.label.copy(color = NgColors.TextPrimary),
            )
        }
    }
}

@Composable
internal fun SimpleHomePanel(
    widgets: List<Int>,
    controller: WidgetController,
    onOpenSettings: () -> Unit,
    onUseStandardHome: () -> Unit,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var removingWidget by rememberSaveable { mutableStateOf<Int?>(null) }
    GlassSheet(onDismiss = onDismiss) {
        BasicText(
            text = stringResource(R.string.simple_home_quick_panel),
            style = NgType.title.copy(color = NgColors.TextPrimary),
        )
        SettingsRow(title = stringResource(R.string.menu_settings), onClick = onOpenSettings)
        SettingsRow(
            title = stringResource(R.string.simple_home_use_standard),
            onClick = onUseStandardHome,
        )
        WidgetsPage(
            ids = widgets,
            controller = controller,
            onAdd = onAddWidget,
            onLongPress = { id, _ -> removingWidget = id },
            modifier = Modifier.weight(1f, fill = false),
        )
    }
    removingWidget?.let { id ->
        AlertDialog(
            onDismissRequest = { removingWidget = null },
            title = { Text(stringResource(R.string.simple_home_remove_widget_prompt)) },
            confirmButton = {
                TextButton(onClick = {
                    removingWidget = null
                    onRemoveWidget(id)
                }) { Text(stringResource(R.string.widget_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { removingWidget = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
