// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.audio.AudioRecorder
import app.nagisumi.voice.ime.DictationSession
import kotlinx.coroutines.flow.Flow

@Composable
internal fun VoicePracticeCard(
    packReady: Boolean,
    engineProvider: () -> SpeechEngine,
    framesOverride: (() -> Flow<ShortArray>)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val practice = remember(scope) { VoicePractice(scope) }
    val recorder = remember { AudioRecorder() }
    val currentEngine by rememberUpdatedState(engineProvider)
    val currentPackReady by rememberUpdatedState(packReady)
    val currentFrames by rememberUpdatedState(framesOverride ?: { recorder.frames() })
    val state by practice.state.collectAsStateWithLifecycle()
    var active by remember { mutableStateOf(false) }
    var pendingPermission by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }

    fun begin() {
        if (!active || !currentPackReady) return
        denied = false
        practice.start(currentEngine, currentFrames)
    }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (active && pendingPermission) {
            if (granted) begin() else denied = true
        }
        pendingPermission = false
    }

    LifecycleStartEffect(Unit) {
        active = true
        onStopOrDispose {
            active = false
            pendingPermission = false
            practice.clear()
        }
    }
    LaunchedEffect(packReady) {
        if (!packReady) practice.clear()
    }

    SectionCard(title = stringResource(R.string.voice_practice_title)) {
        Column(
            Modifier.padding(NgSpace.l),
            verticalArrangement = Arrangement.spacedBy(NgSpace.s),
        ) {
            Text(stringResource(R.string.voice_practice_summary))
            if (!packReady) Text(stringResource(R.string.voice_practice_no_pack))
            if (denied) {
                Text(stringResource(R.string.voice_practice_denied))
                TextButton(
                    onClick = {
                        val page = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        runCatching { context.startActivity(page) }
                    },
                ) { Text(stringResource(R.string.voice_practice_permissions)) }
            }
            if (state.error) Text(stringResource(R.string.voice_practice_failed))
            val label = when (state.phase) {
                DictationSession.State.Idle -> R.string.voice_practice_result
                DictationSession.State.Listening -> R.string.voice_practice_listening
                DictationSession.State.Finishing -> R.string.voice_practice_finishing
            }
            OutlinedTextField(
                value = state.text,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(label)) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4,
            )
            val listening = state.phase == DictationSession.State.Listening
            val idle = state.phase == DictationSession.State.Idle
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
            ) {
                TextButton(
                    onClick = {
                        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED
                        ) begin() else {
                            pendingPermission = true
                            permission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    enabled = active && packReady && idle && !pendingPermission,
                ) { Text(stringResource(R.string.voice_practice_start)) }
                TextButton(onClick = practice::stop, enabled = listening) {
                    Text(stringResource(R.string.voice_practice_stop))
                }
                TextButton(onClick = practice::clear, enabled = !idle || state.text.isNotEmpty()) {
                    Text(stringResource(R.string.voice_practice_clear))
                }
            }
        }
    }
}
