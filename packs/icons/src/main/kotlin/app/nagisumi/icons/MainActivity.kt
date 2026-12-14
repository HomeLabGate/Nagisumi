// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.icons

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Color.Black)) {
                IconPreview()
            }
        }
    }
}

@Composable
private fun IconPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.preview_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Text(
            text = stringResource(R.string.preview_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB8B8BE),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 84.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(packIcons) { icon ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(icon.drawableRes),
                        contentDescription = icon.label,
                        modifier = Modifier.size(56.dp),
                    )
                    Text(
                        text = icon.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}
