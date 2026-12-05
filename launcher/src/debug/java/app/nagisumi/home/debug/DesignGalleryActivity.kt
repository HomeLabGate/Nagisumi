// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.FloatingGlassNav
import app.nagisumi.core.design.components.FloatingNavReserve
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.LocalHazeState
import app.nagisumi.core.design.components.NavItem
import app.nagisumi.core.design.components.NgSwitch
import app.nagisumi.core.design.components.RowDivider
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SegmentedToggle
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.components.glass
import app.nagisumi.core.design.components.pressScale
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.components.swipeTabs
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgGlass
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R

/** Debug-only visual and haptic smoke screen; release sources never include it. */
class DesignGalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NagisumiTheme {
                DesignGalleryScreen()
            }
        }
    }
}

@Composable
private fun DesignGalleryScreen() {
    val haptics = rememberHaptics()
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    val title = stringResource(R.string.gallery_title)
    var selectedNav by rememberSaveable { mutableStateOf("home") }
    var showSheet by rememberSaveable { mutableStateOf(false) }

    GlassScreen(
        title = title,
        collapsed = collapsed,
        onSettings = { haptics.tick() },
        overlay = {
            FloatingGlassNav(
                items = listOf(
                    NavItem(
                        key = "home",
                        label = stringResource(R.string.gallery_nav_home),
                        icon = Icons.Outlined.Home,
                    ),
                    NavItem(
                        key = "search",
                        label = stringResource(R.string.gallery_nav_search),
                        icon = Icons.Outlined.Search,
                    ),
                    NavItem(
                        key = "settings",
                        label = stringResource(R.string.gallery_settings),
                        icon = Icons.Outlined.Settings,
                    ),
                ),
                selected = selectedNav,
                onSelect = { selectedNav = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        },
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(bottom = FloatingNavReserve),
            verticalArrangement = Arrangement.spacedBy(NgSpace.m),
        ) {
            item {
                LargeTitle(
                    title = title,
                    subtitle = stringResource(R.string.gallery_subtitle),
                )
            }
            item { ColourSection() }
            item { TypeSection() }
            item { ControlsSection() }
            item { SettingsSection() }
            item { BlurSection() }
            item { EmptyStateSection() }
            item { HapticsSection() }
            item { SheetSection(onOpen = { showSheet = true }) }
        }
    }

    if (showSheet) {
        GlassSheet(onDismiss = { showSheet = false }) { close ->
            Text(
                text = stringResource(R.string.gallery_sheet_title),
                style = NgType.title,
                color = NgColors.TextPrimary,
            )
            Spacer(Modifier.height(NgSpace.s))
            Text(
                text = stringResource(R.string.gallery_sheet_body),
                style = NgType.body,
                color = NgColors.TextSecondary,
            )
            Spacer(Modifier.height(NgSpace.xl))
            GalleryActionButton(
                text = stringResource(R.string.gallery_close_sheet),
                onClick = close,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ColourSection() {
    SectionCard(title = stringResource(R.string.gallery_colours)) {
        val swatches = listOf(
            listOf(
                stringResource(R.string.gallery_colour_background) to NgColors.Background,
                stringResource(R.string.gallery_colour_surface) to NgColors.Surface,
                stringResource(R.string.gallery_colour_surface_high) to NgColors.SurfaceHigh,
                stringResource(R.string.gallery_colour_accent) to NgColors.Accent,
            ),
            listOf(
                stringResource(R.string.gallery_colour_text_primary) to NgColors.TextPrimary,
                stringResource(R.string.gallery_colour_text_secondary) to NgColors.TextSecondary,
                stringResource(R.string.gallery_colour_like) to NgColors.Like,
                stringResource(R.string.gallery_colour_danger) to NgColors.Danger,
            ),
        )
        swatches.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NgSpace.l, vertical = NgSpace.s),
                horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
            ) {
                row.forEach { (label, colour) ->
                    ColourSwatch(
                        label = label,
                        colour = colour,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColourSwatch(label: String, colour: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(NgRadius.Small)
                .background(colour)
                .border(NgGlass.border, NgColors.Divider, NgRadius.Small),
        )
        Spacer(Modifier.height(NgSpace.xs))
        Text(
            text = label,
            style = NgType.caption,
            color = NgColors.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TypeSection() {
    SectionCard(title = stringResource(R.string.gallery_type)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(NgSpace.l),
            verticalArrangement = Arrangement.spacedBy(NgSpace.m),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.gallery_type_clock),
                    style = NgType.clockLarge,
                    color = NgColors.TextPrimary,
                )
                Text(
                    text = stringResource(R.string.gallery_type_clock_caption),
                    style = NgType.caption,
                    color = NgColors.TextSecondary,
                )
            }
            Text(
                text = stringResource(R.string.gallery_type_large_title),
                style = NgType.largeTitle,
                color = NgColors.TextPrimary,
            )
            Text(
                text = stringResource(R.string.gallery_type_title),
                style = NgType.title,
                color = NgColors.TextPrimary,
            )
            Text(
                text = stringResource(R.string.gallery_type_body),
                style = NgType.body,
                color = NgColors.TextPrimary,
            )
            Text(
                text = stringResource(R.string.gallery_type_label),
                style = NgType.label,
                color = NgColors.TextPrimary,
            )
            Text(
                text = stringResource(R.string.gallery_type_caption),
                style = NgType.caption,
                color = NgColors.TextPrimary,
            )
        }
    }
}

@Composable
private fun ControlsSection() {
    val haptics = rememberHaptics()
    var pillSelected by rememberSaveable { mutableStateOf(true) }
    var segment by rememberSaveable { mutableIntStateOf(0) }
    val options = listOf(
        stringResource(R.string.gallery_segment_all),
        stringResource(R.string.gallery_segment_saved),
        stringResource(R.string.gallery_segment_archived),
    )

    SectionCard(title = stringResource(R.string.gallery_controls)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NgSpace.l),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.gallery_icon_button),
                onClick = { haptics.confirm() },
                label = stringResource(R.string.gallery_icon_button),
                hazeState = LocalHazeState.current,
            )
            GlassPill(
                text = stringResource(R.string.gallery_pill),
                selected = pillSelected,
                onClick = {
                    pillSelected = !pillSelected
                    haptics.tick()
                },
            )
        }
        SegmentedToggle(
            options = options,
            selected = segment,
            onSelect = {
                segment = it
                haptics.tick()
            },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = NgSpace.l)
                .swipeTabs(
                    count = options.size,
                    index = segment,
                    onChange = {
                        segment = it
                        haptics.tick()
                    },
                ),
        )
    }
}

@Composable
private fun SettingsSection() {
    val haptics = rememberHaptics()
    var checked by rememberSaveable { mutableStateOf(true) }

    SectionCard(title = stringResource(R.string.gallery_settings)) {
        SettingsRow(
            title = stringResource(R.string.gallery_settings_row),
            subtitle = stringResource(R.string.gallery_settings_subtitle),
            icon = Icons.Outlined.Settings,
            onClick = {
                checked = !checked
                haptics.tick()
            },
            trailing = {
                NgSwitch(
                    checked = checked,
                    onChange = {
                        checked = it
                        haptics.tick()
                    },
                )
            },
        )
        RowDivider()
        SettingsRow(
            title = stringResource(R.string.gallery_disabled_row),
            enabled = false,
        )
    }
}

@Composable
private fun BlurSection() {
    SectionCard(title = stringResource(R.string.gallery_blur)) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(NgSpace.l),
        ) {
            Image(
                painter = painterResource(R.drawable.gallery_gradient),
                contentDescription = stringResource(R.string.gallery_gradient_description),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(NgRadius.Card),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .align(Alignment.Center)
                    .glass(
                        shape = NgRadius.Card,
                        hazeState = LocalHazeState.current,
                    )
                    .padding(NgSpace.l),
            ) {
                Text(
                    text = stringResource(R.string.gallery_blur_card),
                    style = NgType.body,
                    color = NgColors.TextPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun EmptyStateSection() {
    val haptics = rememberHaptics()
    SectionCard(title = stringResource(R.string.gallery_empty)) {
        EmptyState(
            icon = Icons.Outlined.Info,
            title = stringResource(R.string.gallery_empty_title),
            body = stringResource(R.string.gallery_empty_body),
            action = {
                GalleryActionButton(
                    text = stringResource(R.string.gallery_empty_action),
                    onClick = { haptics.confirm() },
                )
            },
        )
    }
}

@Composable
private fun HapticsSection() {
    val haptics = rememberHaptics()
    SectionCard(title = stringResource(R.string.gallery_haptics)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NgSpace.l),
            horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
        ) {
            GalleryActionButton(
                text = stringResource(R.string.gallery_tick),
                onClick = { haptics.tick() },
                modifier = Modifier.weight(1f),
            )
            GalleryActionButton(
                text = stringResource(R.string.gallery_confirm),
                onClick = { haptics.confirm() },
                modifier = Modifier.weight(1f),
            )
            GalleryActionButton(
                text = stringResource(R.string.gallery_reject),
                onClick = { haptics.reject() },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SheetSection(onOpen: () -> Unit) {
    SectionCard(title = stringResource(R.string.gallery_sheet)) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(NgSpace.l),
            contentAlignment = Alignment.Center,
        ) {
            GalleryActionButton(
                text = stringResource(R.string.gallery_open_sheet),
                onClick = onOpen,
            )
        }
    }
}

@Composable
private fun GalleryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Text(
        text = text,
        modifier = modifier
            .pressScale(interaction)
            .clip(NgRadius.Pill)
            .background(NgColors.GlassFill)
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(horizontal = NgSpace.l, vertical = NgSpace.m),
        style = NgType.label,
        color = NgColors.TextPrimary,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}
