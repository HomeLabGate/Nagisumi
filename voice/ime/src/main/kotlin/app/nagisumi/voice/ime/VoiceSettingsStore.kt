// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import android.content.Context
import app.nagisumi.voice.asr.AuthType
import app.nagisumi.voice.asr.ProfilePreset
import app.nagisumi.voice.asr.ServerProfile
import app.nagisumi.voice.core.Snippet

/**
 * Persists [VoiceSettings] in app-private preferences, shared by the
 * launcher settings screen and the IME service (same app, same process
 * family). The IME reloads on every input view start, so edits apply to
 * the next dictation without restarting anything.
 */
class VoiceSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): VoiceSettings {
        val defaults = VoiceSettings()
        return VoiceSettings(
            holdToTalk = prefs.getBoolean(KEY_HOLD, defaults.holdToTalk),
            autoStopOnSilence = prefs.getBoolean(KEY_AUTO_STOP, defaults.autoStopOnSilence),
            sessionLimitSeconds = prefs.getInt(KEY_LIMIT, defaults.sessionLimitSeconds),
            endOfTurnPauseMs = prefs.getLong(KEY_EOT_PAUSE, defaults.endOfTurnPauseMs),
            packId = prefs.getString(KEY_PACK, defaults.packId) ?: defaults.packId,
            cleanupSelfCorrection = prefs.getBoolean(
                KEY_CLEANUP_CORRECTION,
                defaults.cleanupSelfCorrection,
            ),
            cleanupSpokenPunctuation = prefs.getBoolean(
                KEY_CLEANUP_PUNCTUATION,
                defaults.cleanupSpokenPunctuation,
            ),
            cleanupNumberedLists = prefs.getBoolean(
                KEY_CLEANUP_LISTS,
                defaults.cleanupNumberedLists,
            ),
            dictionaryTerms = VoiceSettingsCodec.parseTerms(
                prefs.getString(KEY_DICTIONARY, "").orEmpty(),
            ),
            snippets = VoiceSettingsCodec.parseSnippets(
                prefs.getString(KEY_SNIPPETS, "").orEmpty(),
            ),
            localHistory = prefs.getBoolean(KEY_HISTORY, defaults.localHistory),
            engine = runCatching {
                VoiceEngine.valueOf(prefs.getString(KEY_ENGINE, null).orEmpty())
            }.getOrDefault(defaults.engine),
            serverProfile = ServerProfile(
                name = prefs.getString(KEY_SERVER_NAME, null)
                    ?: defaults.serverProfile.name,
                preset = runCatching {
                    ProfilePreset.valueOf(prefs.getString(KEY_SERVER_PRESET, null).orEmpty())
                }.getOrDefault(defaults.serverProfile.preset),
                baseUrl = prefs.getString(KEY_SERVER_URL, "").orEmpty(),
                authType = runCatching {
                    AuthType.valueOf(prefs.getString(KEY_SERVER_AUTH, null).orEmpty())
                }.getOrDefault(defaults.serverProfile.authType),
                customHeaderName = prefs.getString(KEY_SERVER_HEADER, "").orEmpty(),
                sttModel = prefs.getString(KEY_SERVER_MODEL, null)
                    ?: defaults.serverProfile.sttModel,
                trustUserCa = prefs.getBoolean(KEY_SERVER_TRUST_CA, false),
                languages = VoiceSettingsCodec.parseTerms(
                    prefs.getString(KEY_SERVER_LANGUAGES, "").orEmpty(),
                ),
            ),
        )
    }

    fun save(settings: VoiceSettings) {
        prefs.edit()
            .putBoolean(KEY_HOLD, settings.holdToTalk)
            .putBoolean(KEY_AUTO_STOP, settings.autoStopOnSilence)
            .putInt(KEY_LIMIT, settings.sessionLimitSeconds)
            .putLong(KEY_EOT_PAUSE, settings.endOfTurnPauseMs)
            .putString(KEY_PACK, settings.packId)
            .putBoolean(KEY_CLEANUP_CORRECTION, settings.cleanupSelfCorrection)
            .putBoolean(KEY_CLEANUP_PUNCTUATION, settings.cleanupSpokenPunctuation)
            .putBoolean(KEY_CLEANUP_LISTS, settings.cleanupNumberedLists)
            .putString(KEY_DICTIONARY, VoiceSettingsCodec.formatTerms(settings.dictionaryTerms))
            .putString(KEY_SNIPPETS, VoiceSettingsCodec.formatSnippets(settings.snippets))
            .putBoolean(KEY_HISTORY, settings.localHistory)
            .putString(KEY_ENGINE, settings.engine.name)
            .putString(KEY_SERVER_NAME, settings.serverProfile.name)
            .putString(KEY_SERVER_PRESET, settings.serverProfile.preset.name)
            .putString(KEY_SERVER_URL, settings.serverProfile.baseUrl)
            .putString(KEY_SERVER_AUTH, settings.serverProfile.authType.name)
            .putString(KEY_SERVER_HEADER, settings.serverProfile.customHeaderName)
            .putString(KEY_SERVER_MODEL, settings.serverProfile.sttModel)
            .putBoolean(KEY_SERVER_TRUST_CA, settings.serverProfile.trustUserCa)
            .putString(
                KEY_SERVER_LANGUAGES,
                VoiceSettingsCodec.formatTerms(settings.serverProfile.languages),
            )
            .apply()
    }

    private companion object {
        const val PREFS = "voice_settings"
        const val KEY_HOLD = "hold_to_talk"
        const val KEY_AUTO_STOP = "auto_stop_on_silence"
        const val KEY_LIMIT = "session_limit_seconds"
        const val KEY_EOT_PAUSE = "end_of_turn_pause_ms"
        const val KEY_PACK = "pack_id"
        const val KEY_CLEANUP_CORRECTION = "cleanup_self_correction"
        const val KEY_CLEANUP_PUNCTUATION = "cleanup_spoken_punctuation"
        const val KEY_CLEANUP_LISTS = "cleanup_numbered_lists"
        const val KEY_DICTIONARY = "dictionary_terms"
        const val KEY_SNIPPETS = "snippets"
        const val KEY_HISTORY = "local_history"
        const val KEY_ENGINE = "engine"
        const val KEY_SERVER_NAME = "server_name"
        const val KEY_SERVER_PRESET = "server_preset"
        const val KEY_SERVER_URL = "server_url"
        const val KEY_SERVER_AUTH = "server_auth_type"
        const val KEY_SERVER_HEADER = "server_custom_header"
        const val KEY_SERVER_MODEL = "server_model"
        const val KEY_SERVER_TRUST_CA = "server_trust_user_ca"
        const val KEY_SERVER_LANGUAGES = "server_languages"
    }
}

/** Pure text encodings for the dictionary and snippets editors. */
object VoiceSettingsCodec {
    /** One term per line; blank lines and duplicates dropped. */
    fun parseTerms(text: String): List<String> =
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun formatTerms(terms: List<String>): String = terms.joinToString("\n")

    /** One snippet per line as `trigger = expansion`. */
    fun parseSnippets(text: String): List<Snippet> =
        text.lines().mapNotNull { line ->
            val trigger = line.substringBefore('=', "").trim()
            val expansion = line.substringAfter('=', "").trim()
            if (trigger.isEmpty() || expansion.isEmpty()) {
                null
            } else {
                Snippet(trigger, expansion)
            }
        }

    fun formatSnippets(snippets: List<Snippet>): String =
        snippets.joinToString("\n") { "${it.trigger} = ${it.expansion}" }
}
