// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite.llm

import ai.onnxruntime.genai.Generator
import ai.onnxruntime.genai.GeneratorParams
import ai.onnxruntime.genai.Model
import ai.onnxruntime.genai.Tokenizer
import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.rewrite.RewriteEngine
import app.nagisumi.voice.rewrite.RewriteStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.util.concurrent.Executors

/**
 * On-device LLM rewrite engine (ONNX Runtime GenAI, CPU int4) over a model
 * directory downloaded by `:voice:models`. The model loads lazily on first
 * use and stays loaded; generation runs on one dedicated thread (the native
 * generator is not thread-safe) and checks for cancellation between tokens,
 * so cancelling the calling coroutine stops generation promptly.
 */
class LlmRewriteEngine(private val modelDir: File) : RewriteEngine, Closeable {
    override val supports: Set<RewriteStyle> = RewriteStyle.entries.toSet()

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "nagisumi-llm").apply { isDaemon = true }
    }
    private val dispatcher = executor.asCoroutineDispatcher()

    private var model: Model? = null
    private var tokenizer: Tokenizer? = null

    override suspend fun rewrite(
        text: String,
        style: RewriteStyle,
        instruction: String?,
    ): Outcome<String> {
        if (text.isBlank()) return Outcome.Ok(text)
        return try {
            withContext(dispatcher) { generate(text, style, instruction) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Err(e, e.message ?: "On-device rewrite failed")
        }
    }

    private suspend fun generate(
        text: String,
        style: RewriteStyle,
        instruction: String?,
    ): Outcome<String> {
        val loadedModel = model ?: Model(modelDir.absolutePath).also { model = it }
        val loadedTokenizer = tokenizer ?: Tokenizer(loadedModel).also { tokenizer = it }
        val prompt = RewritePrompt.build(text, style, instruction)
        val inputTokens = loadedTokenizer.encode(prompt)
        val inputCount = inputTokens.getSequence(0).size
        GeneratorParams(loadedModel).use { params ->
            params.setSearchOption("max_length", (inputCount + MAX_NEW_TOKENS).toDouble())
            params.setSearchOption("temperature", TEMPERATURE)
            params.setSearchOption("do_sample", true)
            Generator(loadedModel, params).use { generator ->
                generator.appendTokenSequences(inputTokens)
                val stream = loadedTokenizer.createStream()
                val out = StringBuilder()
                while (!generator.isDone) {
                    currentCoroutineContext().ensureActive()
                    generator.generateNextToken()
                    if (generator.isDone) break
                    for (token in generator.getNextTokens()) {
                        out.append(stream.decode(token))
                    }
                }
                val cleaned = RewritePrompt.clean(out.toString())
                return if (cleaned.isEmpty()) {
                    Outcome.Err(
                        IllegalStateException("empty rewrite"),
                        "The model returned an empty rewrite",
                    )
                } else {
                    Outcome.Ok(cleaned)
                }
            }
        }
    }

    override fun close() {
        executor.execute {
            tokenizer?.close()
            model?.close()
            tokenizer = null
            model = null
        }
        executor.shutdown()
    }

    private companion object {
        /** Rewrites are short; VOICE.md budgets at most about 80 output tokens. */
        const val MAX_NEW_TOKENS = 120
        const val TEMPERATURE = 0.3
    }
}
