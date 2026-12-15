// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val reason: BackupError) : Outcome<Nothing>
}

enum class BackupError { TooBig, NotJson, WrongFormat, NewerSchema }

/** Versioned JSON file for moving launcher settings between devices or reinstalls. */
object SettingsBackup {
    const val FORMAT = "nagisumi-launcher-settings"
    const val MAX_BYTES = 256 * 1024

    private val json = Json { prettyPrint = true }

    fun export(settings: LauncherSettings): String {
        // Embedding the codec's own JSON keeps one definition of the stored shape.
        val payload = Json.parseToJsonElement(LauncherSettingsCodec.encode(settings.copy(widgets = emptyList(), widgetHeights = emptyMap())))
        val root = JsonObject(
            mapOf(
                "format" to JsonPrimitive(FORMAT),
                "schemaVersion" to JsonPrimitive(LauncherSettings.SCHEMA_VERSION),
                "settings" to payload,
            ),
        )
        return json.encodeToString(JsonElement.serializer(), root)
    }

    /**
     * Never throws. Widget ids are dropped: they belong to the AppWidgetHost of the device that
     * exported them and mean nothing on another install.
     */
    fun import(text: String): Outcome<LauncherSettings> {
        if (text.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
            return Outcome.Failure(BackupError.TooBig)
        }
        val root = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return Outcome.Failure(BackupError.NotJson)
        if (root["format"]?.jsonPrimitive?.contentOrNull != FORMAT) {
            return Outcome.Failure(BackupError.WrongFormat)
        }
        val version = root["schemaVersion"]?.jsonPrimitive?.intOrNull
            ?: return Outcome.Failure(BackupError.WrongFormat)
        if (version > LauncherSettings.SCHEMA_VERSION) {
            return Outcome.Failure(BackupError.NewerSchema)
        }
        val payload = root["settings"] as? JsonObject
            ?: return Outcome.Failure(BackupError.WrongFormat)
        val decoded = LauncherSettingsCodec.decode(payload.toString())
        return Outcome.Success(decoded.copy(widgets = emptyList(), widgetHeights = emptyMap()))
    }
}
