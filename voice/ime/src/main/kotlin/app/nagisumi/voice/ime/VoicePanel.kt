// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgGlass
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType

/** What tapping the mic does right now. */
enum class VoicePanelAction { Dictate, AllowMicrophone, DownloadPack }

/**
 * The voice panel (docs/DESIGN.md): 280 dp glass sheet, transcript line,
 * big circular mic, switch-keyboard button bottom-left. Tap the mic to
 * start or stop dictation; without mic permission or a downloaded pack
 * the tap opens the matching fix instead and the line above says so.
 */
@Composable
fun VoicePanel(
    state: DictationSession.State,
    transcript: String,
    message: String?,
    action: VoicePanelAction,
    onMicClick: () -> Unit,
    onSwitchKeyboard: () -> Unit,
) {
    val listening = state == DictationSession.State.Listening
    val line = when {
        transcript.isNotEmpty() -> transcript
        message != null -> message
        listening -> stringResource(R.string.voice_panel_listening)
        state == DictationSession.State.Finishing ->
            stringResource(R.string.voice_panel_finishing)
        action == VoicePanelAction.AllowMicrophone ->
            stringResource(R.string.voice_panel_allow_mic)
        action == VoicePanelAction.DownloadPack ->
            stringResource(R.string.voice_panel_download_pack)
        else -> stringResource(R.string.voice_panel_transcript_hint)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(NgRadius.Sheet)
            .background(NgColors.Background)
            .border(NgGlass.border, NgColors.GlassBorderBottom, NgRadius.Sheet)
            .padding(horizontal = NgSpace.screenH, vertical = NgSpace.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = line,
            style = NgType.body,
            color = if (transcript.isNotEmpty()) {
                NgColors.TextPrimary
            } else {
                NgColors.TextSecondary
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(if (listening) NgColors.Surface else NgColors.SurfaceHigh)
                .border(
                    NgGlass.border,
                    if (listening) NgColors.TextPrimary else NgColors.GlassBorderTop,
                    CircleShape,
                )
                .clickable(onClick = onMicClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (listening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                contentDescription = stringResource(
                    if (listening) R.string.voice_panel_stop else R.string.voice_panel_mic,
                ),
                tint = NgColors.TextPrimary,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onSwitchKeyboard) {
                Icon(
                    imageVector = Icons.Outlined.Keyboard,
                    contentDescription = stringResource(
                        R.string.voice_panel_switch_keyboard,
                    ),
                    tint = NgColors.TextSecondary,
                )
            }
        }
    }
}
