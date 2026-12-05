// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.design.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.R
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Standard non-feed screen: scrolling content that feeds the frosted glass, a One UI large title
 * (rendered by the content as its first item) and a compact bar that appears when it scrolls away.
 */
@Composable
fun GlassScreen(
    title: String,
    collapsed: Boolean,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    val provided = LocalHazeState.current
    val own = rememberHazeState()
    val haze = provided ?: own
    CompositionLocalProvider(LocalHazeState provides haze) {
        Box(
            Modifier
                .fillMaxSize()
                .background(NgColors.Background),
        ) {
            content(Modifier.fillMaxSize().hazeSource(haze))
            GlassScreenTopBar(title, collapsed, onBack) {
                actions()
                if (onBack == null) {
                    onSettings?.let { SettingsButton(it) }
                }
            }
            overlay()
        }
    }
}

@Composable
fun LazyListState.collapsedState(): State<Boolean> =
    remember(this) {
        derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 220 }
    }

@Composable
fun LazyGridState.collapsedState(): State<Boolean> =
    remember(this) {
        derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 220 }
    }

/** Gear in the top bar of every main tab: Settings, servers and accounts live behind it. */
@Composable
fun SettingsButton(onClick: () -> Unit) = GlassIconButton(
    icon = Icons.Outlined.Settings,
    contentDescription = stringResource(R.string.settings_and_servers),
    onClick = onClick,
    size = 40.dp,
    hazeState = LocalHazeState.current,
)

/** Compact top bar used by the scaffold while the large content title is scrolled away. */
@Composable
private fun GlassScreenTopBar(
    title: String,
    collapsed: Boolean,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val haze = LocalHazeState.current
    Box(Modifier.fillMaxWidth()) {
        AnimatedVisibility(collapsed, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .glass(
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                        hazeState = haze,
                        elevation = 0.dp,
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(56.dp),
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(56.dp)
                .padding(horizontal = NgSpace.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack,
                    size = 40.dp,
                    hazeState = haze,
                )
                Spacer(Modifier.width(NgSpace.m))
            }
            AnimatedVisibility(
                visible = collapsed,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NgColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!collapsed) Spacer(Modifier.weight(1f))
            Row(
                horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

@Preview
@Composable
private fun GlassScreenPreview() {
    NagisumiTheme {
        GlassScreen(
            title = stringResource(R.string.settings_and_servers),
            collapsed = true,
            onSettings = {},
        ) { modifier ->
            Box(modifier.background(NgColors.Background))
        }
    }
}
