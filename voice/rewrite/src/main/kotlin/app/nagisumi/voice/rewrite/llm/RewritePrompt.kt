// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite.llm

import app.nagisumi.voice.rewrite.RewriteStyle

/**
 * Pure prompt builder for the on-device LLM rewrite engine. Qwen3 uses the
 * ChatML template; the empty think block keeps it out of thinking mode so the
 * reply is the rewrite itself. Unit-tested without the native runtime.
 */
object RewritePrompt {
    const val SYSTEM =
        "Rewrite the user's message. Keep the meaning and language. " +
            "Output only the rewritten message."

    /** Extra system line per style; CUSTOM uses the user's own instruction. */
    fun styleLine(style: RewriteStyle, instruction: String? = null): String = when (style) {
        RewriteStyle.FIX -> "Fix spelling, grammar and punctuation only."
        RewriteStyle.SHORTER -> "Make it shorter without losing meaning."
        RewriteStyle.FORMAL -> "Make it formal and polite."
        RewriteStyle.FRIENDLY -> "Make it warm and friendly."
        RewriteStyle.LIST -> "Turn it into a short bullet list, one point per line."
        RewriteStyle.CUSTOM -> instruction?.trim().orEmpty()
            .ifEmpty { "Rewrite it clearly." }
    }

    fun build(text: String, style: RewriteStyle, instruction: String? = null): String =
        "<|im_start|>system\n$SYSTEM ${styleLine(style, instruction)}<|im_end|>\n" +
            "<|im_start|>user\n${text.trim()}<|im_end|>\n" +
            "<|im_start|>assistant\n<think>\n\n</think>\n\n"

    /** Strips template leftovers a small model may echo around the rewrite. */
    fun clean(raw: String): String = raw
        .substringBefore("<|im_end|>")
        .substringBefore("<|endoftext|>")
        .replace(Regex("<think>.*?</think>", RegexOption.DOT_MATCHES_ALL), "")
        .trim()
        .trim('"')
        .trim()
}
