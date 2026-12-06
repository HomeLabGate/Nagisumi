// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.home.ui.home.HomeRoot
import app.nagisumi.home.ui.home.HomeViewModel
import app.nagisumi.home.ui.settings.HiddenAppsScreen
import app.nagisumi.home.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val HIDDEN = "settings/hidden"
}

/** Home is the start destination; every other screen is one back press away. */
@Composable
fun AppNav(viewModel: HomeViewModel, onClockClick: () -> Unit) {
    val nav = rememberNavController()
    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        composable(Routes.HOME) {
            HomeRoot(
                viewModel = viewModel,
                onClockClick = onClockClick,
                onOpenHiddenApps = { nav.navigate(Routes.HIDDEN) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.HIDDEN) {
            val hidden by viewModel.hiddenApps.collectAsStateWithLifecycle()
            HiddenAppsScreen(
                apps = hidden,
                iconLoader = viewModel.iconLoader,
                onUnhide = { key -> viewModel.edit { it.withHidden(key, false) } },
                onBack = { nav.popBackStack() },
            )
        }
    }
}
