// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.audio.WavEncoder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Optional engine that sends the whole recording to the user's own
 * OpenAI-compatible STT server (Dewtype's profile) and emits one [AsrEvent.Final].
 * No partials: the server only answers once the recording stops.
 */
class ServerSpeechEngine(
    private val resolved: ResolvedProfile,
    private val client: SttTranscriber = SttClient(),
    private val language: String? = resolved.profile.languageHint,
    private val prompt: String? = null,
) : SpeechEngine {

    override val id: String = ID

    override suspend fun prepare(): Outcome<Unit> {
        val profile = resolved.profile
        return try {
            UrlPolicy.validateUrl(profile.baseUrl)
            AuthHeaderProvider.buildAuthHeader(profile, resolved.secrets)
            require(profile.sttModel.isNotBlank()) { "STT model name is empty." }
            Outcome.Ok(Unit)
        } catch (e: IllegalArgumentException) {
            Outcome.Err(e, e.message ?: "Invalid STT configuration")
        }
    }

    override fun transcribe(frames: Flow<ShortArray>): Flow<AsrEvent> = flow {
        val samples = ArrayList<Short>()
        frames.collect { frame -> frame.forEach { samples.add(it) } }
        if (samples.isEmpty()) {
            emit(AsrEvent.Error("No audio recorded."))
            return@flow
        }
        val profile = resolved.profile
        val authHeader = try {
            AuthHeaderProvider.buildAuthHeader(profile, resolved.secrets)
        } catch (e: IllegalArgumentException) {
            emit(AsrEvent.Error(e.message ?: "Invalid authentication header"))
            return@flow
        }
        val wav = WavEncoder.encodePcm16ToWav(samples.toShortArray())
        when (
            val result = client.transcribe(
                SttTranscribeRequest(
                    baseUrl = profile.baseUrl,
                    audioWavBytes = wav,
                    model = profile.sttModel,
                    language = language,
                    prompt = prompt,
                    authHeader = authHeader,
                    trustUserCa = profile.trustUserCa,
                ),
            )
        ) {
            is SttResult.Success -> emit(AsrEvent.Final(result.text))
            is SttResult.Error -> emit(AsrEvent.Error(result.message))
        }
    }

    override fun release() = Unit

    companion object {
        const val ID = "server"
    }
}

private fun ArrayList<Short>.toShortArray(): ShortArray {
    val out = ShortArray(size)
    for (i in indices) out[i] = this[i]
    return out
}
