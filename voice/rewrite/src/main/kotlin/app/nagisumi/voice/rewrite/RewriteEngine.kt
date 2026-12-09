// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite

import app.nagisumi.core.common.Outcome

/** Rewrite styles offered as chips in the voice panel (ARCHITECTURE section 8). */
enum class RewriteStyle {
    FIX,
    SHORTER,
    FORMAL,
    FRIENDLY,
    LIST,
    CUSTOM,
}

/**
 * A text rewrite engine. The rule-based engine is instant and always
 * available; the on-device LLM engine (task 085) covers the styles rules
 * cannot. [instruction] is the user's own wording for [RewriteStyle.CUSTOM]
 * (and for command mode, task 088); engines ignore it for other styles.
 */
interface RewriteEngine {
    /** Styles this engine can actually perform; check before calling. */
    val supports: Set<RewriteStyle>

    suspend fun rewrite(
        text: String,
        style: RewriteStyle,
        instruction: String? = null,
    ): Outcome<String>
}
