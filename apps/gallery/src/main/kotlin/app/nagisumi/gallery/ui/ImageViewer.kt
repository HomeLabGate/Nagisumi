// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.gallery.R
import coil3.compose.AsyncImage

internal data class ViewerImage(val uri: Uri, val name: String?)

@Composable
internal fun IndexedImageViewer(
    model: GalleryModel,
    id: Long,
    newest: Boolean,
    onBack: () -> Unit,
) {
    val images by remember(model, newest) { model.images(newest) }
        .collectAsStateWithLifecycle(null)
    val indexed = images
    if (indexed == null) {
        Box(
            Modifier.fillMaxSize().background(NgColors.Background),
            contentAlignment = Alignment.Center,
        ) { CircularProgressIndicator() }
    } else {
        val pages = remember(indexed) { indexed.map { ViewerImage(Uri.parse(it.uri), it.name) } }
        ImageViewer(pages, indexed.indexOfFirst { it.id == id }.coerceAtLeast(0), onBack)
    }
}

@Composable
internal fun ImageViewer(images: List<ViewerImage>, initialPage: Int = 0, onBack: () -> Unit) {
    val pager = rememberPagerState(initialPage = initialPage) { images.size }
    var showControls by rememberSaveable { mutableStateOf(true) }
    val current = images.getOrNull(pager.currentPage)
    val title = current?.name ?: stringResource(R.string.gallery_image)
    Box(
        Modifier.fillMaxSize().background(NgColors.Background),
        contentAlignment = Alignment.Center,
    ) {
        if (images.isEmpty()) {
            EmptyState(
                Icons.Outlined.Image,
                stringResource(R.string.gallery_image_unavailable),
                stringResource(R.string.gallery_picture_removed),
            )
        } else {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                key = { images[it].uri.toString() },
            ) { page ->
                val image = images[page]
                var failed by remember(image.uri) { mutableStateOf(false) }
                Box(
                    Modifier.fillMaxSize().clickable { showControls = !showControls },
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = image.uri,
                        contentDescription = image.name ?: stringResource(R.string.gallery_image),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        onError = { failed = true },
                        onSuccess = { failed = false },
                    )
                    if (failed) {
                        EmptyState(
                            Icons.Outlined.Image,
                            stringResource(R.string.gallery_image_unavailable),
                            stringResource(R.string.gallery_image_read_error),
                        )
                    }
                }
            }
        }
        if (showControls || images.isEmpty()) Row(
            Modifier.align(Alignment.TopCenter).statusBarsPadding().fillMaxWidth()
                .padding(NgSpace.m).chromeGlass(NgRadius.Pill),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    stringResource(R.string.gallery_back),
                )
            }
            Text(
                title,
                Modifier.weight(1f).padding(end = NgSpace.l),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showControls && images.size > 1 && current != null) Text(
            stringResource(R.string.gallery_image_position, pager.currentPage + 1, images.size),
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(NgSpace.l).chromeGlass(NgRadius.Pill)
                .padding(horizontal = NgSpace.m, vertical = NgSpace.s),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
