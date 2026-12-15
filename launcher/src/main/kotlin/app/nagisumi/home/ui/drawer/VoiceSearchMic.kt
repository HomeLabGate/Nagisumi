// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.home.R
import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.audio.AudioRecorder
import app.nagisumi.voice.core.CleanupOptions
import app.nagisumi.voice.core.PipelineConfig
import app.nagisumi.voice.ime.DictationSession
import app.nagisumi.voice.ime.DictationSink
import app.nagisumi.voice.ime.VoiceEngine
import app.nagisumi.voice.ime.VoiceSettings
import app.nagisumi.voice.ime.createVoiceEngine
import app.nagisumi.voice.ime.VoiceSettingsStore
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.models.PackStore

/**
 * Mic in the drawer search pill (task 081): in-app dictation with the same
 * engine and [DictationSession] as the voice keyboard, no IME
 * needed. Live partials and committed chunks fill the query as they arrive.
 * With no voice pack installed the tap offers Settings → Voice instead.
 */
@Composable
fun VoiceSearchMic(
    active: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenVoiceSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { PackStore.inFilesDir(context.filesDir) }
    val recorder = remember { AudioRecorder() }
    val currentQuery by rememberUpdatedState(query)
    val currentlyActive by rememberUpdatedState(active)
    val generation = remember { VoiceSearchGeneration() }
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)

    var session by remember { mutableStateOf<DictationSession?>(null) }
    var engine by remember { mutableStateOf<SpeechEngine?>(null) }
    var showDownloadPack by remember { mutableStateOf(false) }
    var pendingStart by remember { mutableStateOf(false) }

    var sessionState by remember { mutableStateOf<DictationSession.State?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(session) {
        sessionState = null
        error = null
        session?.state?.collect { sessionState = it }
    }
    LaunchedEffect(session) { session?.error?.collect { error = it } }
    val listening = sessionState == DictationSession.State.Listening ||
        sessionState == DictationSession.State.Finishing

    LaunchedEffect(error) {
        if (!error.isNullOrBlank()) {
            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
        }
    }
    // Free the native pack once a session ends; the next tap builds a fresh
    // engine so Settings → Voice edits (pack, cleanup) apply immediately.
    LaunchedEffect(sessionState) {
        if (sessionState == DictationSession.State.Idle && engine != null) {
            engine?.release()
            engine = null
            session = null
        }
    }
    fun cancelDictation() {
        generation.invalidate()
        pendingStart = false
        showDownloadPack = false
        session?.cancel()
        session = null
        engine?.release()
        engine = null
    }

    // The sheet stays composed offscreen. Keep its layout stable, but release recording.
    LaunchedEffect(active) { if (!active) cancelDictation() }
    LifecycleStartEffect(Unit) {
        onStopOrDispose { cancelDictation() }
    }

    fun startDictation() {
        val settings = VoiceSettingsStore(context).load()
        val pack = installedPack(store, settings)
        if (settings.engine == VoiceEngine.ON_DEVICE && pack == null) {
            showDownloadPack = true
            return
        }
        val token = generation.start()
        val base = currentQuery.trim()
        var committed = ""
        fun publish(composing: String = "") {
            if (!currentlyActive || !generation.accepts(token)) return
            val text = listOf(base, committed.trim(), composing.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" ")
            currentOnQueryChange(text)
        }
        val sink = object : DictationSink {
            override fun textBeforeCursor(): String =
                listOf(base, committed.trim()).filter { it.isNotEmpty() }
                    .joinToString(" ")

            override fun setComposing(text: String) = publish(text)

            override fun commit(text: String) {
                committed += text
                publish()
            }

            override fun clearComposing() = publish()
        }
        val newEngine = createVoiceEngine(
            context,
            if (pack != null) settings.copy(packId = pack) else settings,
            store,
        )
        engine = newEngine
        session = DictationSession(
            scope = scope,
            engine = newEngine,
            frames = { recorder.frames() },
            sink = sink,
            config = {
                PipelineConfig(
                    cleanupOptions = CleanupOptions(
                        selfCorrection = settings.cleanupSelfCorrection,
                        spokenPunctuation = settings.cleanupSpokenPunctuation,
                        numberedLists = settings.cleanupNumberedLists,
                    ),
                    dictionaryTerms = settings.dictionaryTerms,
                    snippets = settings.snippets,
                )
            },
            settings = { settings },
        ).also { it.start() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (currentlyActive && pendingStart) {
            if (granted) startDictation()
            else Toast.makeText(context, R.string.search_voice_permission_denied, Toast.LENGTH_SHORT)
                .show()
        }
        pendingStart = false
    }

    fun onMicClick() {
        val recording = session
        if (recording != null && recording.state.value != DictationSession.State.Idle) {
            recording.stop()
            return
        }
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingStart = true
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        startDictation()
    }

    val micLabel = stringResource(
        if (listening) R.string.search_voice_stop else R.string.search_voice_start,
    )
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                if (listening) {
                    NgColors.Danger.copy(alpha = 0.25f)
                } else {
                    NgColors.TextTertiary.copy(alpha = 0.25f)
                },
            )
            .semantics(mergeDescendants = true) {
                contentDescription = micLabel
                role = Role.Button
            }
            .clickable(enabled = active) { onMicClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (listening) Icons.Outlined.Stop else Icons.Outlined.Mic,
            contentDescription = null,
            tint = if (listening) NgColors.Danger else NgColors.TextPrimary,
            modifier = Modifier.size(18.dp),
        )
    }

    if (showDownloadPack) {
        AlertDialog(
            onDismissRequest = { showDownloadPack = false },
            title = { Text(stringResource(R.string.search_voice_no_pack_title)) },
            text = { Text(stringResource(R.string.search_voice_no_pack_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDownloadPack = false
                        onOpenVoiceSettings()
                    },
                ) {
                    Text(stringResource(R.string.search_voice_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDownloadPack = false }) {
                    Text(stringResource(R.string.search_voice_cancel))
                }
            },
        )
    }
}

/** The Settings → Voice pack when installed, else any installed English pack. */
private fun installedPack(store: PackStore, settings: VoiceSettings): String? {
    val chosen = ModelPacks.all.firstOrNull { it.id == settings.packId }
    if (chosen != null && store.isInstalled(chosen)) return chosen.id
    return ModelPacks.english.firstOrNull { store.isInstalled(it) }?.id
}
