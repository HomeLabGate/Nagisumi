// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.models

object PackLabels {
    /** English names for every language code the pack catalog covers. */
    private val names = mapOf(
        "ar" to "Arabic",
        "az" to "Azerbaijani",
        "cs" to "Czech",
        "de" to "German",
        "en" to "English",
        "es" to "Spanish",
        "fa" to "Persian",
        "fr" to "French",
        "hi" to "Hindi",
        "id" to "Indonesian",
        "it" to "Italian",
        "km" to "Khmer",
        "mr" to "Marathi",
        "ms" to "Malay",
        "pl" to "Polish",
        "pt" to "Portuguese",
        "ru" to "Russian",
        "sk" to "Slovak",
        "tr" to "Turkish",
        "uk" to "Ukrainian",
        "ur" to "Urdu",
        "uz" to "Uzbek",
        "zh" to "Chinese",
    )

    fun languageName(code: String): String = names[code] ?: code

    /** e.g. "English · Russian · Ukrainian". */
    fun title(pack: ModelPack): String =
        pack.languages.joinToString(" · ") { languageName(it.code) }

    fun subtitle(pack: ModelPack): String =
        "${ModelPacks.formatMb(pack.downloadBytes)} download · " +
            "${ModelPacks.formatMb(pack.installedBytes)} on the phone"
}
