// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import android.content.Context
import app.nagisumi.core.servers.accounts.CredentialStore
import app.nagisumi.voice.asr.ProfileSecrets
import app.nagisumi.voice.asr.ResolvedProfile
import app.nagisumi.voice.asr.ServerSpeechEngine
import app.nagisumi.voice.asr.SpeechEngine
import app.nagisumi.voice.asr.TinyAsrSpeechEngine
import app.nagisumi.voice.models.PackStore
import org.json.JSONObject

/**
 * Server profile secrets, encrypted by the Keystore-backed [CredentialStore]
 * from :core:servers. Only the profile form writes them; dictation reads.
 */
class ServerSecretsStore(context: Context) {
    private val credentials = CredentialStore(context)

    fun load(): ProfileSecrets {
        val raw = credentials.get(KEY) ?: return ProfileSecrets()
        return runCatching {
            val json = JSONObject(raw)
            ProfileSecrets(
                bearerToken = json.optString("bearerToken"),
                basicUsername = json.optString("basicUsername"),
                basicPassword = json.optString("basicPassword"),
                customHeaderValue = json.optString("customHeaderValue"),
            )
        }.getOrDefault(ProfileSecrets())
    }

    fun save(secrets: ProfileSecrets) {
        credentials.put(
            KEY,
            JSONObject()
                .put("bearerToken", secrets.bearerToken)
                .put("basicUsername", secrets.basicUsername)
                .put("basicPassword", secrets.basicPassword)
                .put("customHeaderValue", secrets.customHeaderValue)
                .toString(),
        )
    }

    private companion object {
        const val KEY = "voice.server-profile"
    }
}

/** Builds the dictation engine Settings → Voice selected (task 082). */
fun createVoiceEngine(
    context: Context,
    settings: VoiceSettings,
    packStore: PackStore,
): SpeechEngine = when (settings.engine) {
    VoiceEngine.ON_DEVICE -> TinyAsrSpeechEngine(packStore, settings.packId)
    VoiceEngine.SERVER -> ServerSpeechEngine(
        ResolvedProfile(settings.serverProfile, ServerSecretsStore(context).load()),
    )
}
