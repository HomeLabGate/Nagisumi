// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.home.ui.drawer.DrawerSheet
import app.nagisumi.home.ui.drawer.drawerDraggable
import app.nagisumi.home.ui.drawer.rememberDrawerState
import kotlinx.coroutines.launch

/** Home page plus the drawer, sharing one drag state. */
@Composable
fun HomeRoot(viewModel: HomeViewModel, onClockClick: () -> Unit) {
    val clock by viewModel.clock.collectAsStateWithLifecycle()
    val apps by viewModel.visibleApps.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var openSaved by rememberSaveable { mutableStateOf(false) }
    val drawer = rememberDrawerState(initiallyOpen = openSaved)
    val scope = rememberCoroutineScope()

    LaunchedEffect(drawer.draggable.settledValue) { openSaved = drawer.isOpen }
    BackHandler(enabled = !drawer.isClosed) { scope.launch { drawer.close() } }

    Box(Modifier.fillMaxSize().drawerDraggable(drawer)) {
        HomeScreen(clock = clock, onClockClick = onClockClick)
        DrawerSheet(
            state = drawer,
            apps = apps,
            columns = settings.drawerColumns,
            iconLoader = viewModel.iconLoader,
            onLaunch = viewModel::launch,
        )
    }
}
