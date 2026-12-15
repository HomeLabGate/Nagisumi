// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Wallpaper pack entry point (task 097). The launcher reads the pack
 * through [WallpaperProvider]; opening the app itself shows both
 * collections and applies a wallpaper directly.
 */
class MainActivity : ComponentActivity() {
    private val galleryState by viewModels<WallpaperGalleryState>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color.Black)) {
                WallpaperGallery(galleryState)
            }
        }
    }
}

@Composable
private fun WallpaperGallery(state: WallpaperGalleryState) {
    val context = LocalContext.current.applicationContext
    val collections by produceState(emptyList<WallpaperCollection>(), context) {
        value = withContext(Dispatchers.IO) {
            runCatching { WallpaperIndex.load(context) }.getOrDefault(emptyList())
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.gallery_title),
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
        )
        Text(
            text = stringResource(R.string.gallery_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray,
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            for (collection in collections) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                items(collection.wallpapers, key = { it.id }) { entry ->
                    WallpaperThumbnail(
                        entry = entry,
                        selected = state.selected?.id == entry.id,
                        enabled = !state.applying,
                        onClick = { state.select(entry) },
                    )
                }
            }
        }
        val result = state.status
        if (result != null) {
            Text(
                text = when (result) {
                    ApplyResult.APPLIED -> stringResource(R.string.applied)
                    ApplyResult.BUSY -> stringResource(R.string.apply_busy)
                    ApplyResult.FAILED -> stringResource(R.string.apply_failed)
                },
                color = Color.White,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Button(
            onClick = state::chooseTarget,
            enabled = state.selected != null && !state.applying,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(when {
                state.applying -> R.string.applying
                result == ApplyResult.FAILED || result == ApplyResult.BUSY -> R.string.retry_apply
                else -> R.string.apply
            }))
        }
    }
    if (state.choosing) {
        AlertDialog(
            onDismissRequest = state::dismissTarget,
            title = { Text(stringResource(R.string.apply_target_title)) },
            text = {
                Column {
                    TextButton(onClick = { state.apply(context, WallpaperTarget.HOME) }) {
                        Text(stringResource(R.string.apply_home))
                    }
                    TextButton(onClick = { state.apply(context, WallpaperTarget.LOCK) }) {
                        Text(stringResource(R.string.apply_lock))
                    }
                    TextButton(onClick = { state.apply(context, WallpaperTarget.BOTH) }) {
                        Text(stringResource(R.string.apply_both))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = state::dismissTarget) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun WallpaperThumbnail(
    entry: WallpaperEntry,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val bitmap by produceState<android.graphics.Bitmap?>(null, context, entry.id) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val path = WallpaperIndex.assetPath(entry.id, thumbnail = true) ?: return@runCatching null
                context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val shape = RoundedCornerShape(12.dp)
        val modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(360f / 780f)
            .clip(shape)
            .then(if (selected) Modifier.border(2.dp, Color.White, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
        val thumbnail = bitmap
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail.asImageBitmap(),
                contentDescription = entry.name,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        } else {
            Column(modifier = modifier.background(Color.DarkGray)) {}
        }
        Text(
            text = entry.name,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) Color.White else Color.Gray,
        )
    }
}
