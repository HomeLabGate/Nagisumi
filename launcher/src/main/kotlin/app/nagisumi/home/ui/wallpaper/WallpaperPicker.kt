// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.wallpaper

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.data.WallpaperChoice
import app.nagisumi.home.data.WallpaperRepository
import app.nagisumi.home.data.WallpaperTarget
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val THUMBNAIL_MAX_PX = 360
private const val PREVIEW_MAX_PX = 1080

/**
 * Glass sheet from long-press home -> Wallpaper (task 096): bundled and
 * wallpaper-pack thumbnails, a preview under the home scrim, apply to
 * Home / Lock / Both, and "More..." for the system picker.
 */
@Composable
fun WallpaperPicker(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pack by produceState(emptyList<WallpaperChoice>()) {
        value = withContext(Dispatchers.IO) { WallpaperRepository.packChoices(context) }
    }
    val choices = WallpaperRepository.bundled + pack
    val thumbnails by produceState(emptyMap<String, ImageBitmap>(), choices) {
        value = withContext(Dispatchers.IO) {
            choices.mapNotNull { choice ->
                decode(context, choice, thumbnail = true, THUMBNAIL_MAX_PX)
                    ?.let { choice.key to it }
            }.toMap()
        }
    }
    var selected by remember { mutableStateOf<WallpaperChoice?>(null) }
    var target by remember { mutableStateOf(WallpaperTarget.BOTH) }
    var applying by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(null) }

    GlassSheet(onDismiss = onDismiss) { close ->
        BasicText(
            text = stringResource(R.string.menu_wallpaper),
            style = NgType.title.copy(color = NgColors.TextPrimary),
            modifier = Modifier.padding(vertical = NgSpace.m),
        )
        selected?.let { choice ->
            Preview(choice)
            Row(
                Modifier.fillMaxWidth().padding(top = NgSpace.m),
                horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassPill(
                    text = stringResource(R.string.wallpaper_home),
                    selected = target == WallpaperTarget.HOME,
                    onClick = { target = WallpaperTarget.HOME },
                )
                GlassPill(
                    text = stringResource(R.string.wallpaper_lock),
                    selected = target == WallpaperTarget.LOCK,
                    onClick = { target = WallpaperTarget.LOCK },
                )
                GlassPill(
                    text = stringResource(R.string.wallpaper_both),
                    selected = target == WallpaperTarget.BOTH,
                    onClick = { target = WallpaperTarget.BOTH },
                )
                Box(Modifier.weight(1f))
                GlassPill(
                    text = stringResource(R.string.wallpaper_apply),
                    selected = true,
                    onClick = {
                        if (!applying) {
                            applying = true
                            status = null
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    WallpaperRepository.apply(context, choice, target)
                                }
                                applying = false
                                status = if (ok) {
                                    R.string.wallpaper_applied
                                } else {
                                    R.string.wallpaper_apply_failed
                                }
                            }
                        }
                    },
                )
            }
            status?.let { message ->
                BasicText(
                    text = stringResource(message),
                    style = NgType.body.copy(color = NgColors.TextSecondary),
                    modifier = Modifier.padding(top = NgSpace.s),
                )
            }
        }
        SectionLabel(stringResource(R.string.wallpaper_bundled))
        ThumbnailGrid(
            choices = WallpaperRepository.bundled,
            thumbnails = thumbnails,
            selected = selected,
            onSelect = { selected = it; status = null },
        )
        if (pack.isNotEmpty()) {
            SectionLabel(stringResource(R.string.wallpaper_pack))
            ThumbnailGrid(
                choices = pack,
                thumbnails = thumbnails,
                selected = selected,
                onSelect = { selected = it; status = null },
            )
        }
        BasicText(
            text = stringResource(R.string.wallpaper_more),
            style = NgType.body.copy(color = NgColors.TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    val intent = Intent(Intent.ACTION_SET_WALLPAPER)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                    close()
                }
                .padding(vertical = NgSpace.l),
        )
    }
}

private val WallpaperChoice.key: String get() = "${source.name}:$id"

@Composable
private fun SectionLabel(text: String) {
    BasicText(
        text = text,
        style = NgType.label.copy(color = NgColors.TextSecondary),
        modifier = Modifier.padding(top = NgSpace.l, bottom = NgSpace.s),
    )
}

@Composable
private fun ThumbnailGrid(
    choices: List<WallpaperChoice>,
    thumbnails: Map<String, ImageBitmap>,
    selected: WallpaperChoice?,
    onSelect: (WallpaperChoice) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
        horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
        verticalArrangement = Arrangement.spacedBy(NgSpace.s),
    ) {
        items(choices, key = { it.key }) { choice ->
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.55f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NgColors.SurfaceHigh)
                        .clickable { onSelect(choice) },
                ) {
                    thumbnails[choice.key]?.let { bitmap ->
                        Image(
                            bitmap = bitmap,
                            contentDescription = choice.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (choice == selected) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(NgColors.Accent.copy(alpha = 0.18f)),
                        )
                    }
                }
                BasicText(
                    text = choice.name,
                    style = NgType.label.copy(color = NgColors.TextSecondary),
                    maxLines = 1,
                    modifier = Modifier.padding(top = NgSpace.xs),
                )
            }
        }
    }
}

/** Full preview under the same top/bottom scrim the home screen draws. */
@Composable
private fun Preview(choice: WallpaperChoice) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, choice) {
        value = withContext(Dispatchers.IO) {
            decode(context, choice, thumbnail = false, PREVIEW_MAX_PX)
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(NgRadius.Card)
            .background(NgColors.SurfaceHigh),
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = choice.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(NgColors.HomeScrimTop, NgColors.HomeScrimBottom),
                    ),
                ),
        )
        BasicText(
            text = choice.name,
            style = NgType.body.copy(color = NgColors.TextPrimary),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(NgSpace.l),
        )
    }
}

private fun decode(
    context: Context,
    choice: WallpaperChoice,
    thumbnail: Boolean,
    maxPx: Int,
): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openStream(context, choice, thumbnail)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    } ?: return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxPx || bounds.outHeight / (sample * 2) >= maxPx) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return openStream(context, choice, thumbnail)?.use {
        BitmapFactory.decodeStream(it, null, options)?.asImageBitmap()
    }
}

private fun openStream(
    context: Context,
    choice: WallpaperChoice,
    thumbnail: Boolean,
): InputStream? = if (thumbnail) {
    WallpaperRepository.openThumbnail(context, choice)
} else {
    WallpaperRepository.openWallpaper(context, choice)
}
