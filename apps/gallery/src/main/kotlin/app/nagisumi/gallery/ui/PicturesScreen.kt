// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.data.prefs.Settings
import app.nagisumi.gallery.R
import coil3.compose.AsyncImage

@Composable
internal fun PicturesScreen(
    model: GalleryModel,
    onOpen: (Long, Boolean) -> Unit,
    onFolders: () -> Unit,
    onAbout: () -> Unit,
) {
    val settings by model.settings.collectAsStateWithLifecycle(Settings())
    val newest = settings.picturesNewestFirst
    val images by remember(model, newest) { model.images(newest) }
        .collectAsStateWithLifecycle(null)
    val grid = rememberLazyGridState()
    val collapsed by grid.collapsedState()
    val haptics = rememberHaptics()
    val title = stringResource(R.string.app_name)
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    GlassScreen(
        title = title,
        collapsed = collapsed,
        actions = {
            GlassPill(
                stringResource(if (newest) R.string.gallery_newest else R.string.gallery_oldest),
                selected = false,
                icon = Icons.Outlined.SwapVert,
                onClick = {
                    haptics.tick()
                    model.setNewestFirst(!newest)
                },
            )
            IconButton(onClick = onFolders) {
                Icon(Icons.Outlined.FolderOpen, stringResource(R.string.gallery_folders))
            }
            IconButton(onClick = onAbout) {
                Icon(Icons.Outlined.Info, stringResource(R.string.about_title))
            }
        },
    ) { modifier ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(NgSpace.xxl * 3 + NgSpace.l),
            state = grid,
            modifier = modifier,
            contentPadding = PaddingValues(
                start = NgSpace.xs,
                end = NgSpace.xs,
                bottom = bottom + NgSpace.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(NgSpace.xs),
            verticalArrangement = Arrangement.spacedBy(NgSpace.xs),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val count = images?.size
                val subtitle = count?.let {
                    pluralStringResource(R.plurals.gallery_pictures, it, it)
                }
                LargeTitle(title, subtitle)
            }
            val pictures = images
            if (pictures != null && pictures.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        Icons.Outlined.Image,
                        stringResource(R.string.gallery_no_pictures),
                        stringResource(R.string.gallery_no_pictures_body),
                    )
                }
            }
            items(pictures.orEmpty(), key = { it.id }) { item ->
                AsyncImage(
                    model = Uri.parse(item.thumbUri ?: item.uri),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.aspectRatio(1f).clip(NgRadius.Small)
                        .background(NgColors.Surface).clickable { onOpen(item.id, newest) },
                )
            }
        }
    }
}
