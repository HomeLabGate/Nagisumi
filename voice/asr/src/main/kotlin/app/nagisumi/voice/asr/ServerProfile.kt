// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.asr

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ProfilePreset(val label: String, val urlPlaceholder: String) {
    TAILSCALE_HTTP("Tailscale / private (HTTP)", "http://100.x.y.z:8010"),
    LOCAL_NETWORK_HTTP("Local network (HTTP)", "http://192.168.x.x:8010"),
    PUBLIC_HTTPS("Public domain (HTTPS)", "https://stt.example.com"),
}

@Serializable
enum class AuthType(val label: String) {
    NONE("None"),
    BEARER("Bearer API key"),
    BASIC("HTTP Basic"),
    CUSTOM_HEADER("Custom header"),
}

/**
 * Non-secret server profile metadata, safe to export. Secrets (API keys, Basic
 * password, custom header value) live only in the credential store keyed by [id].
 * Trimmed from Dewtype's profile: cleanup/LLM and on-device engine fields belong
 * to other Nagisumi tasks, so they are not carried here.
 */
@Serializable
data class ServerProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val preset: ProfilePreset = ProfilePreset.TAILSCALE_HTTP,
    val baseUrl: String = "",
    val authType: AuthType = AuthType.BEARER,
    val customHeaderName: String = "",
    val sttModel: String = DEFAULT_STT_MODEL,
    val trustUserCa: Boolean = false,
    /** ISO 639-1 codes this profile is used for. Empty means auto-detect. */
    val languages: List<String> = emptyList(),
    /** Disabled profiles are skipped by auto-detect and by the profile switcher. */
    val enabled: Boolean = true,
) {
    /** Language sent to the speech server, or null to auto-detect. */
    val languageHint: String?
        get() = languages.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            .distinct().singleOrNull()

    companion object {
        const val DEFAULT_STT_MODEL = "whisper-large-v3-turbo"

        fun fromPreset(preset: ProfilePreset, name: String? = null): ServerProfile =
            ServerProfile(
                name = name ?: when (preset) {
                    ProfilePreset.TAILSCALE_HTTP -> "Tailscale"
                    ProfilePreset.LOCAL_NETWORK_HTTP -> "Local Network"
                    ProfilePreset.PUBLIC_HTTPS -> "Public HTTPS"
                },
                preset = preset,
                baseUrl = "",
                authType = AuthType.BEARER,
            )
    }
}

/** Sensitive credentials for a [ServerProfile], kept only in the credential store. */
data class ProfileSecrets(
    val bearerToken: String = "",
    val basicUsername: String = "",
    val basicPassword: String = "",
    val customHeaderValue: String = "",
)

data class ResolvedProfile(
    val profile: ServerProfile,
    val secrets: ProfileSecrets,
)
