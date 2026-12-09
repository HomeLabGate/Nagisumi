// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.ime

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * A user-defined rewrite style (task 089): shown as a chip after the
 * built-ins; tapping it runs the LLM engine with [instruction] as a
 * CUSTOM rewrite. Lives in :voice:ime so the launcher settings screen
 * can edit it without depending on :voice:rewrite in release.
 */
data class CustomRewriteStyle(
    val name: String,
    val instruction: String,
) {
    /** Trimmed and length-capped, or null when either field is blank. */
    fun sanitized(): CustomRewriteStyle? {
        val cleanName = name.trim().take(MAX_NAME_CHARS)
        val cleanInstruction = instruction.trim().take(MAX_INSTRUCTION_CHARS)
        return if (cleanName.isEmpty() || cleanInstruction.isEmpty()) {
            null
        } else {
            CustomRewriteStyle(cleanName, cleanInstruction)
        }
    }

    companion object {
        /** At most this many custom chips, so the panel row stays scannable. */
        const val MAX_STYLES = 6
        const val MAX_NAME_CHARS = 24
        const val MAX_INSTRUCTION_CHARS = 500
    }
}

/** Pure list edits for the settings screen; every result is capped. */
object CustomRewriteStyles {
    /** Sanitizes, drops blanks, and caps at [CustomRewriteStyle.MAX_STYLES]. */
    fun normalize(styles: List<CustomRewriteStyle>): List<CustomRewriteStyle> =
        styles.mapNotNull { it.sanitized() }.take(CustomRewriteStyle.MAX_STYLES)

    /** Moves the style at [index] by [delta] places, clamped to the list. */
    fun move(
        styles: List<CustomRewriteStyle>,
        index: Int,
        delta: Int,
    ): List<CustomRewriteStyle> {
        if (index !in styles.indices) return styles
        val target = (index + delta).coerceIn(styles.indices)
        if (target == index) return styles
        val result = styles.toMutableList()
        result.add(target, result.removeAt(index))
        return result
    }
}

/**
 * One style per line as `name<TAB>instruction`, with backslash escapes for
 * tab, newline, and backslash so instructions keep their wording.
 */
object CustomRewriteStyleCodec {
    fun encode(styles: List<CustomRewriteStyle>): String =
        CustomRewriteStyles.normalize(styles).joinToString("\n") { style ->
            escape(style.name) + "\t" + escape(style.instruction)
        }

    fun decode(text: String): List<CustomRewriteStyle> =
        CustomRewriteStyles.normalize(
            text.lines().mapNotNull { line ->
                val parts = splitEscaped(line)
                if (parts.size == 2) {
                    CustomRewriteStyle(parts[0], parts[1])
                } else {
                    null
                }
            },
        )

    private fun escape(value: String): String = buildString {
        for (char in value) {
            when (char) {
                '\\' -> append("\\\\")
                '\t' -> append("\\t")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(char)
            }
        }
    }

    private fun splitEscaped(line: String): List<String> {
        val parts = mutableListOf<StringBuilder>()
        var current = StringBuilder()
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '\\' && index + 1 < line.length -> {
                    current.append(
                        when (line[index + 1]) {
                            't' -> '\t'
                            'n' -> '\n'
                            'r' -> '\r'
                            else -> line[index + 1]
                        },
                    )
                    index += 2
                }
                char == '\t' -> {
                    parts += current
                    current = StringBuilder()
                    index++
                }
                else -> {
                    current.append(char)
                    index++
                }
            }
        }
        parts += current
        return parts.map { it.toString() }
    }
}

private val Context.rewriteStore: DataStore<Preferences> by preferencesDataStore(
    name = "rewrite_styles",
)

/**
 * Custom rewrite styles and the chosen rewrite model, in Preferences
 * DataStore (task 089). Shared by Settings → Voice and the IME service;
 * the IME reloads on every input view start.
 */
class RewriteStylesStore(context: Context) {
    private val dataStore = context.applicationContext.rewriteStore

    val styles: Flow<List<CustomRewriteStyle>> = dataStore.data.map { prefs ->
        CustomRewriteStyleCodec.decode(prefs[KEY_STYLES].orEmpty())
    }

    /** LlmCatalog id the user picked, or null for first installed. */
    val modelId: Flow<String?> = dataStore.data.map { prefs -> prefs[KEY_MODEL] }

    suspend fun saveStyles(styles: List<CustomRewriteStyle>) {
        dataStore.edit { prefs ->
            prefs[KEY_STYLES] = CustomRewriteStyleCodec.encode(styles)
        }
    }

    suspend fun saveModelId(modelId: String?) {
        dataStore.edit { prefs ->
            if (modelId == null) {
                prefs.remove(KEY_MODEL)
            } else {
                prefs[KEY_MODEL] = modelId
            }
        }
    }

    private companion object {
        val KEY_STYLES = stringPreferencesKey("custom_styles")
        val KEY_MODEL = stringPreferencesKey("rewrite_model_id")
    }
}
