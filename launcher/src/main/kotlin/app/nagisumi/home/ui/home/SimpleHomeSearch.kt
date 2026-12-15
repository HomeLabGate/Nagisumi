// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.IconLoader
import app.nagisumi.home.ui.drawer.AppListRow
import app.nagisumi.home.ui.drawer.SearchPill
import app.nagisumi.home.ui.drawer.VoiceSearchMic
import app.nagisumi.launcher.core.AppEntry
import app.nagisumi.launcher.core.AppKey
import app.nagisumi.launcher.core.AppRole
import app.nagisumi.launcher.core.SearchRanker

/** Local app search. Only the separately labeled web button can leave the launcher. */
@Composable
internal fun SimpleHomeSearch(
    apps: List<AppEntry>,
    roleDefaults: Map<AppRole, String>,
    iconLoader: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onWebSearch: (String) -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, apps, roleDefaults) { SearchRanker.rank(query, apps, roleDefaults) }
    val duplicates = remember(results) {
        results.groupingBy { it.label }.eachCount().filterValues { it > 1 }.keys
    }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        withFrameNanos { }
        keyboard?.show()
    }
    BackHandler(onBack = onDismiss)
    Column(
        Modifier.fillMaxSize()
            .background(NgColors.Background)
            // Keep touches on the overlay even where it has no child control.
            .pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent() }
            }
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .imePadding()
            .padding(horizontal = NgSpace.m),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
        ) {
            SearchPill(
                query = query,
                onQueryChange = { query = it },
                onGo = { results.firstOrNull()?.let { onLaunch(it.key, null) } },
                enabled = true,
                focusOnOpen = true,
                modifier = Modifier.weight(1f),
                mic = {
                    VoiceSearchMic(
                        active = true,
                        query = query,
                        onQueryChange = { query = it },
                        onOpenVoiceSettings = onOpenVoiceSettings,
                    )
                },
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(android.R.string.cancel),
                    tint = NgColors.TextPrimary,
                )
            }
        }
        if (query.isNotBlank()) {
            LazyColumn(Modifier.weight(1f)) {
                if (results.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.simple_search_no_apps),
                            style = NgType.body.copy(color = NgColors.TextSecondary),
                            modifier = Modifier.padding(NgSpace.m),
                        )
                    }
                }
                items(results, key = { it.key.serialize() }) { app ->
                    val profile = if (app.label in duplicates) stringResource(
                        if (app.isWorkProfile) R.string.simple_search_work_profile
                        else R.string.simple_search_personal_profile,
                    ) else null
                    AppListRow(
                        app, iconLoader, onLaunch, onLongPress = null, secondaryLabel = profile,
                    )
                }
                item {
                    TextButton(onClick = { onWebSearch(query.trim()) }) {
                        Text(stringResource(R.string.search_web, query.trim()))
                    }
                }
            }
        }
    }
}
