// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import app.nagisumi.home.R
import app.nagisumi.voice.asr.DewtypeProfileImport
import app.nagisumi.voice.ime.VoiceEngine
import app.nagisumi.voice.ime.VoiceSettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Register above navigation so an external result survives Home leaving Voice settings. */
@Composable
internal fun rememberVoiceProfilePicker(onImported: () -> Unit): () -> Unit {
    val context = LocalContext.current
    // The picker can return after recomposition; use the current configuration for its toast.
    val resources = rememberUpdatedState(LocalResources.current)
    val store = remember(context) { VoiceSettingsStore(context) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    val text = runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()
                            ?.use { it.readText() }
                    }.getOrNull()
                    val parsed = text?.let { DewtypeProfileImport.parse(it) }
                    if (parsed is DewtypeProfileImport.Result.Ok) {
                        store.save(
                            store.load().copy(
                                engine = VoiceEngine.SERVER,
                                serverProfile = parsed.profile,
                            ),
                        )
                    }
                    parsed
                }
                val message = when (result) {
                    is DewtypeProfileImport.Result.Ok -> {
                        onImported()
                        resources.value.getString(R.string.voice_server_imported, result.profile.name)
                    }
                    is DewtypeProfileImport.Result.Rejected -> result.reason
                    null -> resources.value.getString(R.string.voice_server_import_failed)
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }
    return { picker.launch(arrayOf("application/json", "text/*")) }
}
