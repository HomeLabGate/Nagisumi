// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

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
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.core.design.components.LicenseText
import app.nagisumi.core.design.components.OpenSourceLicensesScreen
import app.nagisumi.office.BuildConfig
import app.nagisumi.office.OfficeIo
import app.nagisumi.office.OfficeOpenRequest
import app.nagisumi.office.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Routes {
    const val HOME = "home"
    const val ABOUT = "about"
    const val DOCUMENT = "document/{uri}?mime={mime}&writable={writable}"

    fun document(request: OfficeOpenRequest): String = buildString {
        append("document/")
        append(Uri.encode(request.uri.toString()))
        append("?writable=")
        append(request.writable)
        request.mime?.let { append("&mime=").append(Uri.encode(it)) }
    }
}

@Composable
internal fun OfficeNav(
    office: OfficeIo,
    pendingOpen: OfficeOpenRequest?,
    onOpenHandled: () -> Unit,
) {
    val nav = rememberNavController()
    val openDocument: (OfficeOpenRequest) -> Unit = { request ->
        nav.navigate(Routes.document(request)) {
            popUpTo(Routes.HOME)
        }
    }
    LaunchedEffect(pendingOpen) {
        if (pendingOpen != null) {
            openDocument(pendingOpen)
            onOpenHandled()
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
            OfficeHomeScreen(
                office = office,
                onOpen = openDocument,
                onAbout = { nav.navigate(Routes.ABOUT) },
            )
        }
        composable(
            Routes.DOCUMENT,
            arguments = listOf(
                navArgument("uri") { type = NavType.StringType },
                navArgument("mime") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("writable") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            val args = entry.arguments
            val uri = args?.getString("uri")?.let(Uri::parse) ?: return@composable
            val request = OfficeOpenRequest(
                uri,
                args.getString("mime"),
                args.getBoolean("writable"),
            )
            DocumentScreen(office, request, onBack = { nav.popBackStack() })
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
