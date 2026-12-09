// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.asr

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Imports a Dewtype profile export (its backup JSON) as a Nagisumi server
 * profile. Secrets are never imported, even when the export contains them:
 * the DTOs below simply have no secret fields, and unknown keys are ignored.
 * The first enabled server profile wins; on-device profiles are skipped.
 */
object DewtypeProfileImport {

    sealed interface Result {
        data class Ok(val profile: ServerProfile) : Result
        data class Rejected(val reason: String) : Result
    }

    private const val MAX_BYTES = 2_000_000
    private const val APP_ID = "dewtype"
    private const val FORMAT_VERSION = 1

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class ExportProfile(
        val id: String = "",
        val name: String = "",
        val preset: String = "",
        val baseUrl: String = "",
        val authType: String = "",
        val customHeaderName: String = "",
        val sttModel: String = "",
        val trustUserCa: Boolean = false,
        val languages: List<String> = emptyList(),
        val enabled: Boolean = true,
        /** Absent in exports saved before Dewtype 0.5.0; those were all server profiles. */
        val engine: String = "SERVER",
    )

    @Serializable
    private data class ExportFile(
        val app: String = "",
        val formatVersion: Int = 0,
        val profiles: List<ExportProfile> = emptyList(),
    )

    fun parse(text: String): Result {
        if (text.length > MAX_BYTES) {
            return Result.Rejected("This file is too large to be a Dewtype export.")
        }
        val file = runCatching { json.decodeFromString<ExportFile>(text) }.getOrNull()
            ?: return Result.Rejected("This is not a Dewtype export file.")
        if (file.app != APP_ID) {
            return Result.Rejected("This file was not made by Dewtype.")
        }
        if (file.formatVersion > FORMAT_VERSION) {
            return Result.Rejected(
                "This export is from a newer version of Dewtype. Update the app and try again.",
            )
        }
        val incoming = file.profiles.firstOrNull { it.enabled && it.engine != "ON_DEVICE" }
            ?: return Result.Rejected("This export has no enabled server profile.")
        val profile = ServerProfile(
            name = incoming.name.ifBlank { "Your server" },
            preset = enumOrDefault(incoming.preset, ProfilePreset.TAILSCALE_HTTP),
            baseUrl = incoming.baseUrl.trim().trimEnd('/'),
            authType = enumOrDefault(incoming.authType, AuthType.BEARER),
            customHeaderName = incoming.customHeaderName,
            sttModel = incoming.sttModel.ifBlank { ServerProfile.DEFAULT_STT_MODEL },
            trustUserCa = incoming.trustUserCa,
            languages = incoming.languages,
            enabled = true,
        )
        return try {
            UrlPolicy.validateUrl(profile.baseUrl)
            Result.Ok(profile)
        } catch (e: IllegalArgumentException) {
            Result.Rejected(e.message ?: "The imported server URL is not usable.")
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}
