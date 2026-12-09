// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.wallpapers

import android.app.WallpaperManager
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * Wallpaper pack entry point (task 097). The launcher reads the pack
 * through [WallpaperProvider]; opening the app itself shows both
 * collections and applies a wallpaper directly.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color.Black)) {
                WallpaperGallery()
            }
        }
    }
}

@Composable
private fun WallpaperGallery() {
    val context = LocalContext.current
    val collections = remember { runCatching { WallpaperIndex.load(context) }.getOrDefault(emptyList()) }
    var selected by remember { mutableStateOf<WallpaperEntry?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val appliedText = stringResource(R.string.applied)
    val failedText = stringResource(R.string.apply_failed)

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
                        selected = selected?.id == entry.id,
                        onClick = {
                            selected = entry
                            status = null
                        },
                    )
                }
            }
        }
        status?.let { Text(text = it, color = Color.White) }
        Button(
            onClick = {
                val entry = selected ?: return@Button
                status = if (applyWallpaper(context, entry)) appliedText else failedText
            },
            enabled = selected != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.apply))
        }
    }
}

@Composable
private fun WallpaperThumbnail(entry: WallpaperEntry, selected: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmap = remember(entry.id) {
        runCatching {
            val path = WallpaperIndex.assetPath(entry.id, thumbnail = true) ?: return@runCatching null
            context.assets.open(path).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val shape = RoundedCornerShape(12.dp)
        val modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(360f / 780f)
            .clip(shape)
            .then(if (selected) Modifier.border(2.dp, Color.White, shape) else Modifier)
            .clickable(onClick = onClick)
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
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

private fun applyWallpaper(context: android.content.Context, entry: WallpaperEntry): Boolean =
    runCatching {
        val path = WallpaperIndex.assetPath(entry.id, thumbnail = false) ?: return false
        context.assets.open(path).use { stream ->
            WallpaperManager.getInstance(context).setStream(
                stream,
                null,
                true,
                WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK,
            )
        }
        true
    }.getOrDefault(false)
