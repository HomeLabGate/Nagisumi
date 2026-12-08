// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.core

sealed class PipelineResult {
    data class Success(
        val finalText: String,
        val rawText: String,
        val textAfterCleanup: String,
        val cleanupUsedFallback: Boolean = false,
    ) : PipelineResult()

    data object NoSpeech : PipelineResult()
    data class Error(val message: String) : PipelineResult()
}

/** What a cleanup pass returns: the cleaned text, and whether it fell back. */
data class CleanupOutcome(
    val text: String,
    val usedFallback: Boolean = false,
)

/** Settings the pure text pipeline needs; storage lives in later tasks. */
data class PipelineConfig(
    val language: Language = Language.EN,
    val cleanupEnabled: Boolean = false,
    val cleanupOptions: CleanupOptions = CleanupOptions(),
    val baseCleanupPrompt: String = "",
    val style: WritingStyle = WritingStyle.AS_SPOKEN,
    val dictionaryTerms: List<String> = emptyList(),
    val snippets: List<Snippet> = emptyList(),
    val transcriptGuard: Boolean = true,
)

/**
 * The pure text half of Dewtype's dictation pipeline: transcript guard,
 * optional AI cleanup, style shaping, then snippet expansion.
 *
 * Audio capture, speech recognition and the cleanup network call are not
 * here; the caller supplies the raw transcript and, when cleanup is wanted,
 * a [cleanup] function that receives the text and the full system prompt.
 * Those parts arrive with the ASR and IME tasks.
 */
class DictationPipeline(
    private val cleanup: ((text: String, systemPrompt: String) -> CleanupOutcome)? = null,
) {
    fun process(
        raw: String,
        config: PipelineConfig = PipelineConfig(),
        selectedTextForCommand: String? = null,
    ): PipelineResult {
        val guard = TranscriptGuard.inspect(
            raw,
            setOf(config.language),
            config.transcriptGuard,
        )
        val rawText = guard.text
        if (rawText.isBlank()) return PipelineResult.NoSpeech

        val isCommand = !selectedTextForCommand.isNullOrBlank()
        val cleanupFn = cleanup
        val shouldRunCleanup = cleanupFn != null && (isCommand ||
            (config.cleanupEnabled &&
                CleanupRules.shouldClean(config.cleanupOptions, rawText, config.language)))
        var workingText = rawText
        var fallbackUsed = false

        // A command rewrites the selection, so no writing style is applied.
        val style = if (isCommand) WritingStyle.AS_SPOKEN else config.style

        if (shouldRunCleanup && cleanupFn != null) {
            val styleHint = StyleFormatter.promptHint(style)
            val prompt = DictionarySnippetProcessor.buildLlmSystemPrompt(
                config.baseCleanupPrompt +
                    CleanupRules.addendum(config.cleanupOptions, config.language) +
                    styleHint.let { if (it.isEmpty()) "" else "\n- $it" },
                config.dictionaryTerms,
            )
            val outcome = cleanupFn(rawText, prompt)
            workingText = outcome.text
            fallbackUsed = outcome.usedFallback
        }

        val styled = StyleFormatter.apply(workingText, style)
        val expanded = DictionarySnippetProcessor.applySnippets(styled, config.snippets)

        return PipelineResult.Success(
            finalText = expanded,
            rawText = rawText,
            textAfterCleanup = workingText,
            cleanupUsedFallback = fallbackUsed,
        )
    }
}
