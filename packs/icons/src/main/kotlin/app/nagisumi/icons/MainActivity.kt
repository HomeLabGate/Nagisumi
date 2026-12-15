// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.icons

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** One icon in the pack, shown on the preview screen. */
data class PackIcon(val label: String, val drawableRes: Int)

/** Every icon the pack ships; keep in sync with res/xml/drawable.xml. */
val packIcons: List<PackIcon> = listOf(
    PackIcon("Nagisumi", R.drawable.ink_launcher),
    PackIcon("Feed", R.drawable.ink_feed),
    PackIcon("Files", R.drawable.ink_files),
    PackIcon("Gallery", R.drawable.ink_gallery),
    PackIcon("Music", R.drawable.ink_music),
    PackIcon("Nearby", R.drawable.ink_nearby),
    PackIcon("Notes", R.drawable.ink_notes),
    PackIcon("Office", R.drawable.ink_office),
    PackIcon("Player", R.drawable.ink_player),
    PackIcon("Nagikura", R.drawable.ink_nagikura),
    PackIcon("Kakehashi", R.drawable.ink_kakehashi),
    PackIcon("Scrollback", R.drawable.ink_scrollback),
    PackIcon("Voice", R.drawable.ink_voice),
    PackIcon("Icon Packs", R.drawable.ink_packs),
    PackIcon("Wallpapers", R.drawable.ink_wallpapers),
    PackIcon("Nagisumi Web", R.drawable.ink_web),
    PackIcon("Nagisumi Downloads", R.drawable.ink_downloads),
    PackIcon("Phone", R.drawable.icon_phone),
    PackIcon("Messages", R.drawable.icon_messages),
    PackIcon("Camera", R.drawable.icon_camera),
    PackIcon("Clock", R.drawable.icon_clock),
    PackIcon("Calculator", R.drawable.icon_calculator),
    PackIcon("Calendar", R.drawable.icon_calendar),
    PackIcon("Maps", R.drawable.icon_maps),
    PackIcon("Browser", R.drawable.icon_browser),
    PackIcon("Settings", R.drawable.ink_settings),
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
    var monochrome by rememberSaveable { mutableStateOf(false) }
    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize().background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        columns = GridCells.Adaptive(minSize = 100.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                Text(
                    text = stringResource(R.string.preview_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.preview_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB8B8BE),
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = stringResource(
                        if (supportsLook) R.string.preview_nagisumi_help else R.string.preview_manual_help,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB8B8BE),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                if (supportsLook) {
                    TextButton(onClick = openLook) { Text(stringResource(R.string.preview_open_look)) }
                }
                FilterChip(
                    selected = monochrome,
                    onClick = { monochrome = !monochrome },
                    label = { Text(stringResource(R.string.preview_monochrome)) },
                )
            }
        }
        items(packIcons, key = { it.drawableRes }) { icon ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(icon.drawableRes),
                    contentDescription = null, // The adjacent text names this decorative preview once.
                    modifier = Modifier.size(56.dp),
                    colorFilter = if (monochrome) ColorFilter.tint(Color(0xFFEDE6D7)) else null,
                )
                Text(
                    text = icon.label,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
        }
    }
}
