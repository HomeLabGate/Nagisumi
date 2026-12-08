// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import android.content.Context
import android.net.Uri
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.nagisumi.core.design.components.LicenseText
import app.nagisumi.core.design.components.OpenSourceLicensesScreen
import app.nagisumi.gallery.AppContainer
import app.nagisumi.gallery.BuildConfig
import app.nagisumi.gallery.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Routes {
    const val HOME = "home"
    const val FOLDERS = "folders"
    const val ABOUT = "about"
    const val IMAGE = "image/{uri}"
    const val PICTURE = "picture/{id}/{newest}"
}

@Composable
internal fun GalleryNav(container: AppContainer, image: Uri?, onImageHandled: () -> Unit) {
    val nav = rememberNavController()
    val model: GalleryModel = viewModel { GalleryModel(container) }
    LaunchedEffect(image) {
        if (image != null) {
            nav.navigate("image/${Uri.encode(image.toString())}") { popUpTo(Routes.HOME) }
            onImageHandled()
        }
    }

    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        composable(Routes.HOME) {
            PicturesScreen(
                model,
                onOpen = { id, newest -> nav.navigate("picture/$id/$newest") },
                onFolders = { nav.navigate(Routes.FOLDERS) },
                onAbout = { nav.navigate(Routes.ABOUT) },
            )
        }
        composable(Routes.FOLDERS) {
            FoldersScreen(model, onBack = { nav.popBackStack() })
        }
        composable(
            Routes.IMAGE,
            arguments = listOf(navArgument("uri") { type = NavType.StringType }),
        ) { entry ->
            val uri = entry.arguments?.getString("uri")?.let(Uri::parse) ?: return@composable
            ImageViewer(listOf(ViewerImage(uri, null)), onBack = { nav.popBackStack() })
        }
        composable(
            Routes.PICTURE,
            arguments = listOf(
                navArgument("id") { type = NavType.LongType },
                navArgument("newest") { type = NavType.BoolType },
            ),
        ) { entry ->
            val arguments = entry.arguments ?: return@composable
            IndexedImageViewer(
                model,
                arguments.getLong("id"),
                arguments.getBoolean("newest"),
                onBack = { nav.popBackStack() },
            )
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
