// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun WallpaperPreview(
    designs: List<WallpaperEntry>,
    initial: WallpaperEntry,
    state: WallpaperGalleryState,
) {
    val context = LocalContext.current
    val pager = rememberPagerState(
        initialPage = designs.indexOfFirst { it.id == initial.id }.coerceAtLeast(0),
        pageCount = { designs.size },
    )
    val scope = rememberCoroutineScope()
    var clock by rememberSaveable { mutableStateOf(false) }
    var icons by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = !state.choosing) { state.closePreview() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = !state.applying && !state.choosing,
            key = { designs[it].id },
        ) { index -> PreviewArtwork(designs[index]) }

        if (clock || icons) {
            Column(
                Modifier.align(Alignment.Center).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (clock) {
                    Text(
                        stringResource(R.string.preview_sample_clock),
                        color = Color.White,
                        style = MaterialTheme.typography.displayLarge,
                    )
                }
                if (icons) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(4) {
                            Box(
                                Modifier.size(32.dp).background(
                                    Color.White.copy(alpha = 0.62f),
                                    RoundedCornerShape(8.dp),
                                ),
                            )
                        }
                    }
                }
            }
        }

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.8f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = state::closePreview, enabled = !state.applying) {
                    Text(stringResource(R.string.preview_close))
                }
                Text(
                    designs[pager.currentPage].name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                )
            }
            Box(Modifier.weight(1f))
            Column(
                Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.8f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    stringResource(R.string.preview_position, pager.currentPage + 1, designs.size),
                    color = Color.White,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = clock,
                        onClick = { clock = !clock },
                        label = { Text(stringResource(R.string.preview_clock)) },
                    )
                    FilterChip(
                        selected = icons,
                        onClick = { icons = !icons },
                        label = { Text(stringResource(R.string.preview_icons)) },
                    )
                    TextButton(
                        onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                        enabled = pager.currentPage > 0 && !state.applying,
                    ) { Text(stringResource(R.string.preview_previous)) }
                    TextButton(
                        onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                        enabled = pager.currentPage < designs.lastIndex && !state.applying,
                    ) { Text(stringResource(R.string.preview_next)) }
                }
                val previewResult = state.status.takeIf {
                    designs[pager.currentPage].id == state.selected?.id
                }
                if (previewResult != null) {
                    Text(
                        stringResource(
                            when (previewResult) {
                                ApplyResult.APPLIED -> R.string.applied
                                ApplyResult.BUSY -> R.string.apply_busy
                                ApplyResult.FAILED -> R.string.apply_failed
                            },
                        ),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = Color.White,
                    )
                }
                Button(
                    onClick = { state.chooseTarget(designs[pager.settledPage]) },
                    enabled = !state.applying && !pager.isScrollInProgress,
                ) {
                    Text(
                        stringResource(
                            when {
                                state.applying -> R.string.applying
                                previewResult == ApplyResult.FAILED ||
                                    previewResult == ApplyResult.BUSY -> R.string.retry_apply
                                else -> R.string.apply
                            },
                        ),
                    )
                }
            }
        }
    }

    if (state.choosing) {
        AlertDialog(
            onDismissRequest = state::dismissTarget,
            title = { Text(stringResource(R.string.apply_target_title)) },
            text = {
                Column(Modifier.selectableGroup()) {
                    for (target in WallpaperTarget.entries) {
                        Row(
                            Modifier.fillMaxWidth().selectable(
                                selected = target == state.destination,
                                role = Role.RadioButton,
                                onClick = { state.selectTarget(target) },
                            ).padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(target == state.destination, onClick = null)
                            Text(
                                stringResource(
                                    when (target) {
                                        WallpaperTarget.HOME -> R.string.apply_home
                                        WallpaperTarget.LOCK -> R.string.apply_lock
                                        WallpaperTarget.BOTH -> R.string.apply_both
                                    },
                                ),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { state.apply(context) },
                    enabled = state.destination != null,
                ) { Text(stringResource(R.string.apply_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = state::dismissTarget) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun PreviewArtwork(entry: WallpaperEntry) {
    val context = LocalContext.current.applicationContext
    val bitmap by produceState<Bitmap?>(null, context, entry.id) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val path = WallpaperIndex.assetPath(entry.id, thumbnail = false)
                    ?: return@runCatching null
                context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
