// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.gallery.R
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlin.math.abs

internal data class ViewerImage(
    val uri: Uri,
    val name: String?,
    val stableKey: String = uri.toString(),
)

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
        val pages = remember(indexed) {
            indexed.map { ViewerImage(Uri.parse(it.uri), it.name, stableKey = it.id.toString()) }
        }
        val selection by model.selection.collectAsStateWithLifecycle()
        ImageViewer(pages, requestedKey = id.toString(), onBack = onBack) { current ->
            val entry = remember(indexed, current) { indexed.firstOrNull { it.id.toString() == current } }
            if (entry != null) {
                androidx.compose.material3.TextButton(onClick = { model.toggleSelection(entry) }) {
                    Text(stringResource(
                        if (entry.id in selection.chosen) R.string.gallery_viewer_deselect
                        else R.string.gallery_viewer_select,
                    ))
                }
            }
        }
    }
}

@Composable
internal fun ImageViewer(
    images: List<ViewerImage>,
    requestedKey: String? = images.firstOrNull()?.stableKey,
    onBack: () -> Unit,
    selectionAction: (@Composable (String) -> Unit)? = null,
) {
    val pageKeys = remember(images) { images.map(ViewerImage::stableKey) }
    var selectedKey by rememberSaveable(requestedKey) { mutableStateOf(requestedKey) }
    val selectedIndex = viewerPageIndex(pageKeys, selectedKey)
    var showControls by rememberSaveable(requestedKey) { mutableStateOf(true) }
    if (selectedIndex == null) {
        Box(
            Modifier.fillMaxSize().background(NgColors.Background),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                Icons.Outlined.Image,
                stringResource(R.string.gallery_image_unavailable),
                stringResource(R.string.gallery_picture_removed),
            )
            ViewerToolbar(
                Modifier.align(Alignment.TopCenter),
                title = stringResource(R.string.gallery_image),
                onBack = onBack,
            )
        }
        return
    }
    // An index is valid only for this exact ordering. On a replacement list, start
    // at the saved media key before composing any page from the new list.
    key(requestedKey, pageKeys) {
        ViewerPages(
            images, selectedIndex, showControls, { showControls = !showControls }, onBack,
            selectionAction,
        ) { page ->
            pageKeys.getOrNull(page)?.let { selectedKey = it }
        }
    }
}

@Composable
private fun ViewerPages(
    images: List<ViewerImage>,
    initialPage: Int,
    showControls: Boolean,
    toggleControls: () -> Unit,
    onBack: () -> Unit,
    selectionAction: (@Composable (String) -> Unit)?,
    onSettledPage: (Int) -> Unit,
) {
    val pager = rememberPagerState(initialPage = initialPage) { images.size }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { onSettledPage(it) }
    }
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val current = images.getOrNull(pager.currentPage)
    val title = current?.name ?: stringResource(R.string.gallery_image)
    Box(
        Modifier.fillMaxSize().background(NgColors.Background),
        contentAlignment = Alignment.Center,
    ) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            key = { images[it].stableKey },
        ) { page ->
            ZoomableViewerPage(
                image = images[page],
                showControls = showControls,
                toggleControls = toggleControls,
                onBack = onBack,
                onEdge = { remainder ->
                    val direction = if ((remainder < 0) != rtl) 1 else -1
                    val destination = page + direction
                    if (pager.settledPage == page && destination in images.indices &&
                        !pager.isScrollInProgress
                    ) {
                        scope.launch { pager.animateScrollToPage(destination) }
                    }
                },
            )
        }
        if (showControls) {
            ViewerToolbar(Modifier.align(Alignment.TopCenter), title, onBack) {
                if (current != null) selectionAction?.invoke(current.stableKey)
            }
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

private val ZoomSaver = listSaver<ViewerTransform, Float>(
    save = { listOf(it.scale, it.x, it.y) },
    restore = { ViewerTransform(it[0], it[1], it[2]) },
)

@Composable
private fun ZoomableViewerPage(
    image: ViewerImage,
    showControls: Boolean,
    toggleControls: () -> Unit,
    onBack: () -> Unit,
    onEdge: (Float) -> Unit,
) {
    var transform by rememberSaveable(image.stableKey, stateSaver = ZoomSaver) {
        mutableStateOf(ViewerTransform())
    }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var intrinsic by remember(image.uri) { mutableStateOf(Size.Unspecified) }
    var failed by remember(image.uri) { mutableStateOf(false) }
    val bounds = fitViewerBounds(viewport.width.toFloat(), viewport.height.toFloat(),
        if (intrinsic == Size.Unspecified) 0f else intrinsic.width,
        if (intrinsic == Size.Unspecified) 0f else intrinsic.height)
    LaunchedEffect(bounds) {
        if (bounds.width > 0f && bounds.height > 0f) transform = transform.apply(bounds).value
    }
    val latestBounds by rememberUpdatedState(bounds)
    val latestEdge by rememberUpdatedState(onEdge)
    Box(
        Modifier.fillMaxSize().clipToBounds().onSizeChanged { viewport = it }
            .pointerInput(image.stableKey) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var gestureOwned = false
                    var sawPinch = false
                    var edgeTravel = 0f
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val fingers = event.changes.count { it.pressed && it.previousPressed }
                        if (fingers >= 2) sawPinch = true
                        val delta = event.calculatePan()
                        val zoom = event.calculateZoom()
                        if (fingers > 0 && (delta != Offset.Zero || zoom != 1f) &&
                            (sawPinch || transform.scale > 1f || gestureOwned)
                        ) {
                            gestureOwned = true
                            val focus = event.calculateCentroid(useCurrent = false)
                            val result = transform.apply(
                                bounds = latestBounds,
                                zoom = if (sawPinch) zoom else 1f,
                                dx = delta.x,
                                dy = delta.y,
                                focusX = if (focus == Offset.Unspecified) 0f else focus.x - size.width / 2f,
                                focusY = if (focus == Offset.Unspecified) 0f else focus.y - size.height / 2f,
                            )
                            transform = result.value
                            edgeTravel = if (sawPinch || abs(delta.y) > abs(delta.x) ||
                                abs(result.leftoverX) < .5f
                            ) 0f else extendViewerEdgeTravel(edgeTravel, result.leftoverX)
                            event.changes.forEach { if (it.pressed) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (!sawPinch && abs(edgeTravel) >= 64.dp.toPx()) latestEdge(edgeTravel)
                }
            }.clickable(onClick = toggleControls),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = image.uri,
            contentDescription = image.name ?: stringResource(R.string.gallery_image),
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = transform.scale
                scaleY = transform.scale
                translationX = transform.x
                translationY = transform.y
            },
            contentScale = ContentScale.Fit,
            onError = { failed = true },
            onSuccess = { success ->
                failed = false
                intrinsic = success.painter.intrinsicSize
            },
        )
        if (failed) {
            EmptyState(
                Icons.Outlined.Image,
                stringResource(R.string.gallery_image_unavailable),
                stringResource(R.string.gallery_image_read_error),
            )
            if (!showControls) ViewerToolbar(
                Modifier.align(Alignment.TopCenter),
                stringResource(R.string.gallery_image),
                onBack,
            )
        } else if (showControls && intrinsic != Size.Unspecified) {
            TextButton(
                onClick = {
                    transform = if (transform.scale > 1f) ViewerTransform()
                    else transform.apply(bounds, zoom = 2f).value
                },
                modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                    .padding(NgSpace.m).chromeGlass(NgRadius.Pill),
            ) {
                Text(stringResource(if (transform.scale > 1f) R.string.gallery_zoom_reset
                    else R.string.gallery_zoom_in))
            }
        }
    }
}

@Composable
private fun ViewerToolbar(
    modifier: Modifier,
    title: String,
    onBack: () -> Unit,
    action: @Composable () -> Unit = {},
) {
    Row(
        modifier.statusBarsPadding().fillMaxWidth().padding(NgSpace.m).chromeGlass(NgRadius.Pill),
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
        action()
    }
}
