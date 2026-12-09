// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Decides whether the focused field holds secrets. Nagisumi Voice never
 * records for such fields: the mic is disabled and the panel shows a note.
 *
 * Rewritten from Dewtype's accessibility-node version for the IME's
 * [EditorInfo]: a pure function over `inputType` and `imeOptions`, so it is
 * unit-testable on the JVM (task 079a).
 */
object SensitiveFieldPolicy {

    fun isSensitive(inputType: Int, imeOptions: Int): Boolean {
        if (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0) return true
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (cls) {
            InputType.TYPE_CLASS_TEXT ->
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER ->
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    fun isSensitive(info: EditorInfo?): Boolean =
        info != null && isSensitive(info.inputType, info.imeOptions)
}
