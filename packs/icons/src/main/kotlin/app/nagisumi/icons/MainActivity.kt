// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.icons

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** One icon in the pack, shown on the preview screen. */
data class PackIcon(val label: String, val drawableRes: Int, val inkArtwork: Boolean = false)

private fun ink(label: String, drawableRes: Int) = PackIcon(label, drawableRes, inkArtwork = true)

/** Every icon the pack ships; keep in sync with res/xml/drawable.xml. */
val packIcons: List<PackIcon> = listOf(
    ink("Nagisumi", R.drawable.ink_launcher),
    ink("Feed", R.drawable.ink_feed),
    ink("Files", R.drawable.ink_files),
    ink("Gallery", R.drawable.ink_gallery),
    ink("Music", R.drawable.ink_music),
    ink("Nearby", R.drawable.ink_nearby),
    ink("Notes", R.drawable.ink_notes),
    ink("Office", R.drawable.ink_office),
    ink("Player", R.drawable.ink_player),
    ink("Nagikura", R.drawable.ink_nagikura),
    ink("Kakehashi", R.drawable.ink_kakehashi),
    ink("Scrollback", R.drawable.ink_scrollback),
    ink("Voice", R.drawable.ink_voice),
    ink("Icon Packs", R.drawable.ink_packs),
    ink("Wallpapers", R.drawable.ink_wallpapers),
    ink("Nagisumi Web", R.drawable.ink_web),
    ink("Nagisumi Downloads", R.drawable.ink_downloads),
    PackIcon("Phone", R.drawable.icon_phone),
    PackIcon("Messages", R.drawable.icon_messages),
    PackIcon("Camera", R.drawable.icon_camera),
    PackIcon("Clock", R.drawable.icon_clock),
    PackIcon("Calculator", R.drawable.icon_calculator),
    PackIcon("Calendar", R.drawable.icon_calendar),
    PackIcon("Maps", R.drawable.icon_maps),
    PackIcon("Browser", R.drawable.icon_browser),
    ink("Settings", R.drawable.ink_settings),
    PackIcon("Contacts", R.drawable.icon_contacts),
    PackIcon("Mail", R.drawable.icon_mail),
    PackIcon("Photos", R.drawable.icon_photos),
)

/**
 * Icon pack entry point. Launchers discover the pack through the ADW/Nova
 * theme intent filters in the manifest and read res/xml/appfilter.xml;
 * opening the app itself just previews every icon.
 */
class MainActivity : ComponentActivity() {
    private var supportsLook by mutableStateOf(false)

    private fun lookIntent() = Intent("app.nagisumi.home.action.OPEN_LOOK")
        .setPackage("app.nagisumi.home")

    override fun onResume() {
        super.onResume()
        supportsLook = lookIntent().resolveActivity(packageManager) != null
    }

    private fun openLook() {
        try {
            startActivity(lookIntent())
        } catch (_: ActivityNotFoundException) {
            supportsLook = false
        } catch (_: SecurityException) {
            supportsLook = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color.Black)) {
                IconPreview(supportsLook, ::openLook)
            }
        }
    }
}

@Composable
private fun IconPreview(supportsLook: Boolean, openLook: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf<Int?>(null) }
    val browsing = rememberLazyGridState()
    val searching = rememberLazyGridState()
    val filtered = remember(query) { packIcons.filter { matchesBundledIcon(it.label, query) } }
    val hasQuery = query.isNotBlank()
    LaunchedEffect(query) {
        if (hasQuery) searching.scrollToItem(0)
    }

    Column(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
        OutlinedTextField(
            query,
            { query = it },
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
            label = { Text(stringResource(R.string.preview_search)) },
            singleLine = true,
            trailingIcon = {
                if (query.isNotEmpty()) {
                    val clear = stringResource(R.string.preview_clear_search)
                    val stroke = MaterialTheme.colorScheme.onSurface
                    IconButton(
                        onClick = { query = "" },
                        modifier = Modifier.semantics { contentDescription = clear },
                    ) {
                        ComposeCanvas(Modifier.size(20.dp)) {
                            val start = size.minDimension * 0.25f
                            val end = size.minDimension * 0.75f
                            drawLine(stroke, Offset(start, start), Offset(end, end),
                                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(stroke, Offset(start, end), Offset(end, start),
                                strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }
                }
            },
        )
        Text(
            pluralStringResource(R.plurals.preview_results, filtered.size, filtered.size),
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB8B8BE),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyVerticalGrid(
            state = if (hasQuery) searching else browsing,
            modifier = Modifier.weight(1f),
            columns = GridCells.Adaptive(minSize = 100.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (!hasQuery) item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text(
                        stringResource(R.string.preview_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        stringResource(R.string.preview_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB8B8BE),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        stringResource(if (supportsLook) R.string.preview_nagisumi_help
                            else R.string.preview_manual_help),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB8B8BE),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    if (supportsLook) TextButton(onClick = openLook) {
                        Text(stringResource(R.string.preview_open_look))
                    }
                }
            }
            if (filtered.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    stringResource(R.string.preview_no_matches),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            items(filtered, key = { it.drawableRes }) { icon ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                        detail = icon.drawableRes
                    }.padding(vertical = 4.dp),
                ) {
                    Image(
                        painterResource(icon.drawableRes),
                        contentDescription = null, // The label is the tile's only spoken name.
                        modifier = Modifier.size(56.dp),
                    )
                    Text(
                        icon.label,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
            }
        }
    }

    packIcons.firstOrNull { it.drawableRes == detail }?.let { icon ->
        IconComparison(icon) { detail = null }
    }
}

@Composable
private fun IconComparison(icon: PackIcon, dismiss: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val mask by produceState<ImageBitmap?>(null, icon.drawableRes) {
        value = if (!icon.inkArtwork) null else withContext(Dispatchers.Default) {
            runCatching {
                val source = context.getDrawable(icon.drawableRes)?.mutate()
                    ?: return@runCatching null
                val size = 192
                val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                source.setBounds(0, 0, size, size)
                source.draw(Canvas(bitmap))
                val pixels = IntArray(size * size)
                bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
                for (i in pixels.indices) pixels[i] = inkPreviewPixel(pixels[i])
                if (pixels.none { (it ushr 24) > 0 }) null
                else {
                    bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
                    bitmap.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(icon.label) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(painterResource(icon.drawableRes), contentDescription = null,
                        modifier = Modifier.size(56.dp))
                    Text(stringResource(R.string.preview_original))
                }
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(56.dp).background(Color(0xFF151517)),
                        contentAlignment = Alignment.Center) {
                        val mono = mask
                        if (mono != null) Image(mono, contentDescription = null,
                            modifier = Modifier.size(46.dp))
                        else Image(painterResource(icon.drawableRes), contentDescription = null,
                            modifier = Modifier.size(56.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.preview_monochrome))
                        Text(stringResource(if (mask != null) R.string.preview_monochrome_tint
                            else R.string.preview_monochrome_missing),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = dismiss) { Text(stringResource(R.string.preview_close_details)) }
        },
    )
}
