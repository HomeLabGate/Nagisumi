// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgGlass
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.voice.rewrite.RewriteStyle
import kotlinx.coroutines.withTimeoutOrNull

/** What tapping the mic does right now. */
enum class VoicePanelAction { Dictate, AllowMicrophone, DownloadPack, SensitiveField }

/**
 * The voice panel (docs/DESIGN.md): 280 dp glass sheet, transcript line,
 * big circular mic, switch-keyboard button bottom-left. Tap the mic to
 * start or stop dictation, or hold it when hold-to-talk is on; without mic
 * permission or a downloaded pack the tap opens the matching fix instead,
 * and in a sensitive field the mic is disabled (task 079a). While
 * listening a ring breathes around the mic and a red dot shows.
 */
@Composable
fun VoicePanel(
    state: DictationSession.State,
    transcript: String,
    message: String?,
    action: VoicePanelAction,
    holdToTalk: Boolean,
    onMicClick: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldRelease: () -> Unit,
    onSwitchKeyboard: () -> Unit,
    editingSelection: Boolean = false,
    showRewriteChips: Boolean = false,
    runningStyle: RewriteStyle? = null,
    customStyles: List<CustomRewriteStyle> = emptyList(),
    runningCustomStyle: CustomRewriteStyle? = null,
    undoAvailable: Boolean = false,
    onRewriteChip: (RewriteStyle) -> Unit = {},
    onCustomRewriteChip: (CustomRewriteStyle) -> Unit = {},
    onUndoRewrite: () -> Unit = {},
) {
    val listening = state == DictationSession.State.Listening
    val sensitive = action == VoicePanelAction.SensitiveField
    val line = when {
        sensitive -> stringResource(R.string.voice_panel_sensitive)
        editingSelection && transcript.isNotEmpty() -> stringResource(
            R.string.voice_panel_editing_selection_instruction,
            transcript,
        )
        editingSelection -> stringResource(R.string.voice_panel_editing_selection)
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
    val view = LocalView.current
    var wasListening by remember { mutableStateOf(false) }
    LaunchedEffect(listening) {
        if (listening != wasListening) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            wasListening = listening
        }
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
            color = if (transcript.isNotEmpty() && !sensitive) {
                NgColors.TextPrimary
            } else {
                NgColors.TextSecondary
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (showRewriteChips) {
            Spacer(Modifier.height(NgSpace.m))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val busy = runningStyle != null || runningCustomStyle != null
                for (style in REWRITE_CHIPS) {
                    if (style == runningStyle) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = NgColors.TextPrimary,
                            strokeWidth = 2.dp,
                        )
                    }
                    GlassPill(
                        text = stringResource(style.labelRes()),
                        selected = style == runningStyle,
                        onClick = { if (!busy) onRewriteChip(style) },
                    )
                }
                // Custom styles (task 089) follow the built-ins, in the
                // order set in Settings → Voice → Rewrite styles.
                for (custom in customStyles) {
                    if (custom == runningCustomStyle) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = NgColors.TextPrimary,
                            strokeWidth = 2.dp,
                        )
                    }
                    GlassPill(
                        text = custom.name,
                        selected = custom == runningCustomStyle,
                        onClick = { if (!busy) onCustomRewriteChip(custom) },
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Box(contentAlignment = Alignment.Center) {
            if (listening) BreathingRing()
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .alpha(if (sensitive) 0.4f else 1f)
                    .clip(CircleShape)
                    .background(if (listening) NgColors.Surface else NgColors.SurfaceHigh)
                    .border(
                        NgGlass.border,
                        if (listening) NgColors.TextPrimary else NgColors.GlassBorderTop,
                        CircleShape,
                    )
                    .semantics {
                        role = Role.Button
                        if (sensitive) {
                            disabled()
                        } else {
                            onClick {
                                onMicClick()
                                true
                            }
                        }
                    }
                    .pointerInput(sensitive, holdToTalk) {
                        if (sensitive) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitPointerEvent().changes
                                    .firstOrNull { it.changedToDown() } ?: continue
                                down.consume()
                                val up = withTimeoutOrNull(HoldGesture.HOLD_MS) {
                                    var change = awaitPointerEvent().changes
                                        .first { it.id == down.id }
                                    while (!change.changedToUp()) {
                                        change.consume()
                                        change = awaitPointerEvent().changes
                                            .first { it.id == down.id }
                                    }
                                    change
                                }
                                if (up != null) {
                                    up.consume()
                                    onMicClick()
                                    continue
                                }
                                val holdStarted = HoldGesture.onHeld(
                                    holdToTalk,
                                    HoldGesture.HOLD_MS,
                                ) == HoldGesture.Press.HOLD_START
                                if (holdStarted) onHoldStart()
                                var change = awaitPointerEvent().changes
                                    .first { it.id == down.id }
                                while (!change.changedToUp()) {
                                    change.consume()
                                    change = awaitPointerEvent().changes
                                        .first { it.id == down.id }
                                }
                                change.consume()
                                when (
                                    HoldGesture.onRelease(holdStarted, false, false)
                                ) {
                                    HoldGesture.Press.HOLD_RELEASE_STOP -> onHoldRelease()
                                    HoldGesture.Press.TAP_TOGGLE -> onMicClick()
                                    else -> Unit
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (listening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                    contentDescription = stringResource(
                        if (listening) R.string.voice_panel_stop else R.string.voice_panel_mic,
                    ),
                    tint = if (sensitive) NgColors.TextSecondary else NgColors.TextPrimary,
                    modifier = Modifier.size(40.dp),
                )
            }
            if (listening) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = 6.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(NgColors.Danger),
                )
            }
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
            Spacer(Modifier.weight(1f))
            if (undoAvailable) {
                GlassPill(
                    text = stringResource(R.string.voice_panel_undo),
                    selected = false,
                    onClick = onUndoRewrite,
                )
            }
        }
    }
}

/** Expanding, fading ring around the mic while listening. */
@Composable
private fun BreathingRing() {
    val transition = rememberInfiniteTransition(label = "voice-ring")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "voice-ring-scale",
    )
    val alpha by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "voice-ring-alpha",
    )
    Box(
        modifier = Modifier
            .size(88.dp)
            .scale(scale)
            .alpha(alpha)
            .border(NgGlass.border, NgColors.TextPrimary, CircleShape),
    )
}

/** Chips shown after dictation, in panel order (task 087). */
private val REWRITE_CHIPS = listOf(
    RewriteStyle.FIX,
    RewriteStyle.SHORTER,
    RewriteStyle.FORMAL,
    RewriteStyle.FRIENDLY,
    RewriteStyle.LIST,
)

private fun RewriteStyle.labelRes(): Int = when (this) {
    RewriteStyle.FIX -> R.string.voice_chip_fix
    RewriteStyle.SHORTER -> R.string.voice_chip_shorter
    RewriteStyle.FORMAL -> R.string.voice_chip_formal
    RewriteStyle.FRIENDLY -> R.string.voice_chip_friendly
    RewriteStyle.LIST -> R.string.voice_chip_list
    RewriteStyle.CUSTOM -> R.string.voice_chip_custom
}
