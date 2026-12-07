// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.ui

import android.content.Context
import android.net.Uri
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.core.design.components.LicenseText
import app.nagisumi.core.design.components.OpenSourceLicensesScreen
import app.nagisumi.notes.BuildConfig
import app.nagisumi.notes.NotesApp
import app.nagisumi.notes.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Routes {
    const val NOTES = "notes"
    const val EDITOR = "editor?uri={uri}"
    const val ABOUT = "about"

    fun editor(uri: Uri) = "editor?uri=${Uri.encode(uri.toString())}"
}

@Composable
fun NotesNav(incomingUri: Uri?, onIncomingHandled: () -> Unit) {
    val nav = rememberNavController()
    val application = LocalContext.current.applicationContext as NotesApp
    var openedExternal by rememberSaveable { mutableStateOf(incomingUri != null) }

    LaunchedEffect(incomingUri) {
        if (incomingUri != null) {
            openedExternal = true
            nav.navigate(Routes.editor(incomingUri)) { launchSingleTop = true }
            onIncomingHandled()
        }
    }

    NavHost(
        navController = nav,
        startDestination = Routes.NOTES,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        composable(Routes.NOTES) {
            val notesViewModel: NotesViewModel = viewModel {
                NotesViewModel(application.container.notes, askForFolder = !openedExternal)
            }
            NotesScreen(
                viewModel = notesViewModel,
                onOpen = { node -> nav.navigate(Routes.editor(node.uri)) },
                onAbout = { nav.navigate(Routes.ABOUT) },
            )
        }
        composable(Routes.EDITOR) { entry ->
            val uri = entry.arguments?.getString("uri")?.takeIf { it.isNotBlank() }
                ?.let(Uri::parse)
            if (uri == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                NoteEditorRoute(uri = uri, onBack = { nav.popBackStack() })
            }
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
