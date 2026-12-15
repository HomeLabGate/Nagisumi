// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.FloatingNavReserve
import app.nagisumi.core.design.theme.NgSpace
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import app.nagisumi.core.design.components.NagisumiNavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.core.design.components.FloatingGlassNav
import app.nagisumi.core.design.components.LicenseText
import app.nagisumi.core.design.components.NavItem
import app.nagisumi.core.design.components.OpenSourceLicensesScreen
import app.nagisumi.feed.BuildConfig
import app.nagisumi.feed.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val PLAYLIST = "playlist/{id}"
    const val WATCH = "watch/{kind}/{start}?playlist={playlist}&query={query}&tags={tags}&only={only}&newest={newest}"
    const val FOLDERS = "folders"
    const val DUPLICATES = "duplicates"
    const val ABOUT = "about"
}

@Composable
internal fun FeedNav(model: FeedModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val tabs = listOf(
        NavItem(Routes.HOME, stringResource(R.string.app_name), Icons.Outlined.ViewDay),
        NavItem(
            Routes.LIBRARY,
            stringResource(R.string.feed_library),
            Icons.Outlined.VideoLibrary,
        ),
        NavItem(Routes.SETTINGS, stringResource(R.string.feed_settings), Icons.Outlined.Settings),
    )
    val feedback = remember { SnackbarHostState() }
    val change by model.watchLaterChange.collectAsStateWithLifecycle()
    val saved = stringResource(R.string.feed_watch_later_saved)
    val removed = stringResource(R.string.feed_watch_later_removed)
    val undo = stringResource(R.string.feed_watch_later_undo)
    LaunchedEffect(change) {
        change?.let {
            val result = feedback.showSnackbar(
                if (it.saved) saved else removed,
                actionLabel = undo,
                withDismissAction = true,
                duration = SnackbarDuration.Long,
            )
            model.finishWatchLaterChange(it, result == SnackbarResult.ActionPerformed)
        }
    }
    val onOpen: (FeedSpec, Long) -> Unit = { spec, start ->
        val destination = when (spec) {
            FeedSpec.Liked -> "watch/liked/$start"
            FeedSpec.History -> "watch/history/$start"
            FeedSpec.WatchLater -> "watch/later/$start"
            is FeedSpec.Saved -> "watch/folder/$start?query=${Uri.encode(spec.folder)}" +
                "&only=${spec.unwatched}&newest=${spec.newestFirst}"
            FeedSpec.Hidden -> "watch/hidden/$start"
            is FeedSpec.Playlist -> "watch/playlist/$start?playlist=${spec.id}&only=${spec.unwatched}"
            is FeedSpec.Search -> {
                val query = Uri.encode(spec.query)
                "watch/search/$start?query=$query&tags=${spec.tagIds.joinToString(",")}"
            }
            else -> null
        }
        if (destination != null) nav.navigate(destination)
    }
    Box(Modifier.fillMaxSize()) {
        NagisumiNavHost(
            navController = nav,
            startDestination = Routes.HOME,
        ) {
            composable(Routes.HOME) {
                FeedScreen(
                    model,
                    onFolders = { nav.navigate(Routes.FOLDERS) },
                    onAbout = { nav.navigate(Routes.ABOUT) },
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    model,
                    onOpen,
                    onOpenPlaylist = { nav.navigate("playlist/$it") },
                    onDuplicates = { nav.navigate(Routes.DUPLICATES) },
                )
            }
            composable(Routes.SETTINGS) {
                FeedSettingsScreen(
                    model,
                    onFolders = { nav.navigate(Routes.FOLDERS) },
                    onDuplicates = { nav.navigate(Routes.DUPLICATES) },
                    onAbout = { nav.navigate(Routes.ABOUT) },
                )
            }
            composable(Routes.DUPLICATES) {
                DuplicatesScreen(model, onBack = { nav.popBackStack() })
            }
            composable(Routes.FOLDERS) {
                FoldersScreen(model, onBack = { nav.popBackStack() })
            }
            composable(
                Routes.PLAYLIST,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { screen ->
                val id = screen.arguments?.getLong("id") ?: return@composable
                PlaylistDetailScreen(model, id, { nav.popBackStack() }, onOpen)
            }
            composable(
                Routes.WATCH,
                arguments = listOf(
                    navArgument("kind") { type = NavType.StringType },
                    navArgument("start") { type = NavType.LongType },
                    navArgument("playlist") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("query") { defaultValue = "" },
                    navArgument("tags") { defaultValue = "" },
                    navArgument("only") { type = NavType.BoolType; defaultValue = false },
                    navArgument("newest") { type = NavType.BoolType; defaultValue = true },
                ),
            ) { screen ->
                val args = screen.arguments ?: return@composable
                val source = when (args.getString("kind")) {
                    "liked" -> FeedSpec.Liked
                    "history" -> FeedSpec.History
                    "hidden" -> FeedSpec.Hidden
                    "later" -> FeedSpec.WatchLater
                    "folder" -> FeedSpec.Saved(args.getBoolean("newest"),
                        args.getString("query").orEmpty(), args.getBoolean("only"))
                    "playlist" -> FeedSpec.Playlist(args.getLong("playlist"), args.getBoolean("only"))
                    "search" -> FeedSpec.Search(
                        args.getString("query").orEmpty(),
                        args.getString("tags").orEmpty().split(',')
                            .mapNotNull(String::toLongOrNull),
                    )
                    else -> return@composable
                }
                LibraryFeed(model, source, args.getLong("start"), onBack = { nav.popBackStack() })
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
        val selected = entry?.destination?.route
        if (selected != null && tabs.any { it.key == selected }) {
            FloatingGlassNav(
                items = tabs,
                selected = selected,
                modifier = Modifier.align(Alignment.BottomCenter),
                onSelect = { route ->
                    if (route != selected) nav.navigate(route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        }
        SnackbarHost(feedback, Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            .padding(bottom = if (tabs.any { it.key == selected }) FloatingNavReserve else NgSpace.s))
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
