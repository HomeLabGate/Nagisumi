// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.LicenseText
import app.nagisumi.core.design.components.OpenSourceLicensesScreen
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.data.db.isVideo
import app.nagisumi.player.AppContainer
import app.nagisumi.player.BuildConfig
import app.nagisumi.player.R
import app.nagisumi.player.fullplayer.FullPlayer
import app.nagisumi.player.fullplayer.PlayItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val LocalContainer = compositionLocalOf<AppContainer> {
    error("No AppContainer provided")
}

/** Title at the top of a glass sheet, as in Scrollback. */
@Composable
fun SheetTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        color = NgColors.TextPrimary,
        modifier = Modifier.padding(bottom = NgSpace.l),
    )
}

@Composable
internal fun PlayerNav(container: AppContainer) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            PlayerHome(container, onAbout = { nav.navigate("about") })
        }
        composable("about") {
            val context = LocalContext.current
            val texts by produceState(initialValue = emptyList<LicenseText>(), context) {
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

@Composable
private fun PlayerHome(container: AppContainer, onAbout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val history by container.library.history(false)
        .collectAsStateWithLifecycle(emptyList())
    val recent = history.filter { it.isVideo }.take(50)
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: uri.toString()
            FullPlayer.launch(context, listOf(PlayItem(uri.toString(), name)), 0)
        }
    }
    GlassScreen(
        title = stringResource(R.string.player_title),
        collapsed = collapsed,
        onSettings = onAbout,
    ) { modifier ->
        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            item {
                LargeTitle(
                    title = stringResource(R.string.player_title),
                    subtitle = stringResource(R.string.player_subtitle),
                )
            }
            item {
                SectionCard {
                    SettingsRow(
                        title = stringResource(R.string.player_open_file),
                        icon = Icons.Outlined.FolderOpen,
                        onClick = { picker.launch(arrayOf("video/*")) },
                    )
                }
            }
            if (recent.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.PlayCircleOutline,
                        title = stringResource(R.string.player_no_recent),
                        body = stringResource(R.string.player_no_recent_body),
                    )
                }
            } else {
                item {
                    SectionCard(title = stringResource(R.string.player_recent)) {
                        recent.forEach { item ->
                            SettingsRow(
                                title = item.name,
                                icon = Icons.Outlined.PlayCircleOutline,
                                onClick = {
                                    scope.launch {
                                        FullPlayer.playMedia(context, container, item)
                                    }
                                },
                            )
                        }
                    }
                }
            }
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
