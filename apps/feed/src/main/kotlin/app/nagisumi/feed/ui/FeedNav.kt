// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.content.Context
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.core.design.components.LicenseText
import app.nagisumi.core.design.components.OpenSourceLicensesScreen
import app.nagisumi.feed.AppContainer
import app.nagisumi.feed.BuildConfig
import app.nagisumi.feed.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Routes {
    const val HOME = "home"
    const val FOLDERS = "folders"
    const val ABOUT = "about"
}

@Composable
internal fun FeedNav(container: AppContainer) {
    val nav = rememberNavController()
    val model: FeedModel = viewModel { FeedModel(container) }
    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        composable(Routes.HOME) {
            FeedScreen(
                model,
                onFolders = { nav.navigate(Routes.FOLDERS) },
                onAbout = { nav.navigate(Routes.ABOUT) },
            )
        }
        composable(Routes.FOLDERS) {
            FoldersScreen(model, onBack = { nav.popBackStack() })
        }
        composable(Routes.ABOUT) {
            val context = LocalContext.current
            val texts by produceState(initialValue = emptyList<LicenseText>(), context) {
                // Asset reads stay off the main thread, including on a cold start.
                value = withContext(Dispatchers.IO) { loadLicenseTexts(context) }
            }
            OpenSourceLicensesScreen(
                title = stringResource(R.string.about_title),
                intro = stringResource(R.string.about_intro, BuildConfig.VERSION_NAME),
                texts = texts,
                onBack = { nav.popBackStack() },
            )
        }
    }
}

private fun loadLicenseTexts(context: Context): List<LicenseText> = listOf(
    LicenseText(
        title = context.getString(R.string.licenses_gpl_title),
        summary = context.getString(R.string.licenses_gpl_summary),
        text = readAsset(context, "licenses/GPL-3.0.txt"),
    ),
    LicenseText(
        title = context.getString(R.string.licenses_third_party_title),
        summary = context.getString(R.string.licenses_third_party_summary),
        text = readAsset(context, "licenses/third-party.md"),
    ),
)

private fun readAsset(context: Context, path: String): String =
    runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }
        .getOrDefault("")
