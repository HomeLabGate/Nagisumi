// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.home.system.HomeRole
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
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val context = LocalContext.current
            var isDefault by remember { mutableStateOf(HomeRole.isHeld(context)) }
            val roleRequest = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
            ) { isDefault = HomeRole.isHeld(context) }
            SettingsScreen(
                settings = settings,
                isDefaultHome = isDefault,
                versionName = remember { versionName(context) },
                onEdit = viewModel::edit,
                onSetDefaultHome = { roleRequest.launch(HomeRole.requestIntent(context)) },
                onOpenHiddenApps = { nav.navigate(Routes.HIDDEN) },
                onBack = { nav.popBackStack() },
            )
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

private fun versionName(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull().orEmpty()
