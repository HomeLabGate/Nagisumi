// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite.llm

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.rewrite.RewriteEngine
import app.nagisumi.voice.rewrite.RewriteStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import java.util.concurrent.Executors
import kotlin.math.exp
import kotlin.random.Random

/**
 * On-device LLM rewrite engine over a Qwen3 int4 ONNX export in GenAI layout
 * (model.onnx + genai_config.json + tokenizer.json, downloaded by
 * `:voice:models`).
 *
 * The task named ONNX Runtime GenAI, but its Android AAR is not published to
 * Maven Central and Java/Android requires building it from source, so this
 * runs the same export on ONNX Runtime for Android directly: ChatML prompt,
 * KV-cache decode loop, temperature 0.3, at most 120 new tokens, stop on the
 * end token. Generation runs on one dedicated thread (the session is not
 * thread-safe) and checks for cancellation between tokens.
 */
class LlmRewriteEngine(private val modelDir: File) : RewriteEngine, Closeable {
    override val supports: Set<RewriteStyle> = RewriteStyle.entries.toSet()

    internal var random: Random = Random.Default

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "nagisumi-llm").apply { isDaemon = true }
    }
    private val dispatcher = executor.asCoroutineDispatcher()

    @Volatile
    private var closed = false
    private var session: OrtSession? = null
    private var tokenizer: QwenTokenizer? = null
    private var config: ModelConfig? = null

    override suspend fun rewrite(
        text: String,
        style: RewriteStyle,
        instruction: String?,
    ): Outcome<String> {
        if (text.isBlank()) return Outcome.Ok(text)
        if (closed) {
            return Outcome.Err(IllegalStateException("closed"), "Rewrite engine is closed")
        }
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
        val loaded = load()
        val prompt = RewritePrompt.build(text, style, instruction)
        val promptIds = loaded.tokenizer.encode(prompt)
        val maxNew = minOf(MAX_NEW_TOKENS, loaded.config.contextLength - promptIds.size)
        require(maxNew > 0) { "message is too long for the on-device model" }

        val env = OrtEnvironment.getEnvironment()
        val inputNames = loaded.session.inputNames
        val pastNames = inputNames.filter { loaded.config.isPastName(it) }
        val presentFor = pastNames.associateWith { loaded.config.presentName(it) }
        val hasCache = pastNames.isNotEmpty() &&
            presentFor.values.all { it in loaded.session.outputNames }
        require(pastNames.isEmpty() || hasCache) {
            "model has KV-cache inputs without matching present outputs"
        }

        val generated = mutableListOf<Int>()
        var past: Map<String, OnnxTensor> = if (hasCache) {
            pastNames.associateWith { name -> emptyPastTensor(env, loaded, name) }
        } else {
            emptyMap()
        }
        val initialPast = past.values.toList()
        var previousResult: OrtSession.Result? = null
        var stepIds = promptIds
        var pastLength = 0
        try {
            repeat(maxNew) {
                currentCoroutineContext().ensureActive()
                val inputs = mutableMapOf<String, OnnxTensor>()
                val created = mutableListOf<OnnxTensor>()
                fun put(name: String, tensor: OnnxTensor) {
                    inputs[name] = tensor
                    created += tensor
                }
                try {
                    put(
                        loaded.config.inputIdsName,
                        longTensor(env, stepIds, longArrayOf(1, stepIds.size.toLong())),
                    )
                    if (loaded.config.attentionMaskName in inputNames) {
                        val total = pastLength + stepIds.size
                        put(
                            loaded.config.attentionMaskName,
                            longTensor(env, List(total) { 1 }, longArrayOf(1, total.toLong())),
                        )
                    }
                    if (loaded.config.positionIdsName in inputNames) {
                        val positions = stepIds.indices.map { pastLength + it }
                        put(
                            loaded.config.positionIdsName,
                            longTensor(
                                env,
                                positions,
                                longArrayOf(1, positions.size.toLong()),
                            ),
                        )
                    }
                    for (name in inputNames) {
                        if (name in inputs || name in past) continue
                        put(name, auxiliaryTensor(env, loaded, name, pastLength, stepIds.size))
                    }
                    inputs.putAll(past)
                    val result = loaded.session.run(inputs)
                    try {
                        val logits = logitsRow(result, loaded.config.logitsName, stepIds.size)
                        val next = LlmSampler.sample(logits, TEMPERATURE, random)
                        if (next in loaded.config.eosTokenIds ||
                            next == loaded.tokenizer.addedTokenId("<|im_end|>") ||
                            next == loaded.tokenizer.addedTokenId("<|endoftext|>")
                        ) {
                            result.close()
                            return finish(loaded, generated)
                        }
                        generated += next
                        if (hasCache) {
                            past = presentFor.mapValues { (_, present) ->
                                result.get(present).orElseThrow {
                                    IllegalStateException("missing output $present")
                                } as OnnxTensor
                            }
                            previousResult?.close()
                            previousResult = result
                            pastLength += stepIds.size
                            stepIds = listOf(next)
                        } else {
                            result.close()
                            stepIds = promptIds + generated
                            pastLength = 0
                        }
                    } catch (e: Exception) {
                        if (previousResult !== result) result.close()
                        throw e
                    }
                } finally {
                    created.forEach { it.close() }
                    if (pastLength > 0 || generated.isNotEmpty()) {
                        initialPast.forEach { runCatching { it.close() } }
                    }
                }
            }
            return finish(loaded, generated)
        } finally {
            previousResult?.close()
            initialPast.forEach { runCatching { it.close() } }
        }
    }

    private fun finish(loaded: Loaded, generated: List<Int>): Outcome<String> {
        val cleaned = RewritePrompt.clean(loaded.tokenizer.decode(generated))
        return if (cleaned.isEmpty()) {
            Outcome.Err(
                IllegalStateException("empty rewrite"),
                "The model returned an empty rewrite",
            )
        } else {
            Outcome.Ok(cleaned)
        }
    }

    private fun load(): Loaded {
        val existingSession = session
        val existingTokenizer = tokenizer
        val existingConfig = config
        if (existingSession != null && existingTokenizer != null && existingConfig != null) {
            return Loaded(existingSession, existingTokenizer, existingConfig)
        }
        require(modelDir.isDirectory) { "LLM model is not downloaded" }
        val parsedConfig = ModelConfig.read(File(modelDir, "genai_config.json"))
        val modelFile = File(modelDir, parsedConfig.filename)
        require(modelFile.isFile) { "LLM model file is missing: ${parsedConfig.filename}" }
        val parsedTokenizer = QwenTokenizer.fromFile(File(modelDir, "tokenizer.json"))
        val options = OrtSession.SessionOptions()
        val createdSession = try {
            options.setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(2, 4))
            options.setInterOpNumThreads(1)
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            OrtEnvironment.getEnvironment().createSession(modelFile.absolutePath, options)
        } finally {
            options.close()
        }
        session = createdSession
        tokenizer = parsedTokenizer
        config = parsedConfig
        return Loaded(createdSession, parsedTokenizer, parsedConfig)
    }

    override fun close() {
        closed = true
        executor.execute {
            session?.close()
            session = null
            tokenizer = null
            config = null
        }
        executor.shutdown()
    }

    private data class Loaded(
        val session: OrtSession,
        val tokenizer: QwenTokenizer,
        val config: ModelConfig,
    )

    private data class ModelConfig(
        val filename: String = "model.onnx",
        val contextLength: Int = 40960,
        val eosTokenIds: Set<Int> = setOf(151645, 151643),
        val numKeyValueHeads: Int = 8,
        val headSize: Int = 128,
        val inputIdsName: String = "input_ids",
        val attentionMaskName: String = "attention_mask",
        val positionIdsName: String = "position_ids",
        val logitsName: String = "logits",
        val pastKeyPattern: String = "past_key_values.%d.key",
        val pastValuePattern: String = "past_key_values.%d.value",
        val presentKeyPattern: String = "present.%d.key",
        val presentValuePattern: String = "present.%d.value",
    ) {
        fun isPastName(name: String): Boolean =
            layerOf(pastKeyPattern, name) != null || layerOf(pastValuePattern, name) != null

        fun presentName(pastName: String): String {
            layerOf(pastKeyPattern, pastName)?.let {
                return presentKeyPattern.replace("%d", it.toString())
            }
            val layer = layerOf(pastValuePattern, pastName)
                ?: error("not a KV-cache input: $pastName")
            return presentValuePattern.replace("%d", layer.toString())
        }

        private fun layerOf(pattern: String, name: String): Int? {
            val marker = pattern.indexOf("%d")
            if (marker < 0) return if (pattern == name) 0 else null
            val prefix = pattern.substring(0, marker)
            val suffix = pattern.substring(marker + 2)
            if (!name.startsWith(prefix) || !name.endsWith(suffix)) return null
            return name.removePrefix(prefix).removeSuffix(suffix).toIntOrNull()
        }

        companion object {
            fun read(file: File): ModelConfig {
                if (!file.isFile) return ModelConfig()
                val model = JSONObject(file.readText()).optJSONObject("model")
                    ?: return ModelConfig()
                val decoder = model.optJSONObject("decoder") ?: JSONObject()
                val inputs = decoder.optJSONObject("inputs") ?: JSONObject()
                val outputs = decoder.optJSONObject("outputs") ?: JSONObject()
                val eos = mutableSetOf<Int>()
                when (val value = model.opt("eos_token_id")) {
                    is Number -> eos += value.toInt()
                    is org.json.JSONArray -> {
                        for (i in 0 until value.length()) eos += value.getInt(i)
                    }
                }
                return ModelConfig(
                    filename = decoder.optString("filename", "model.onnx"),
                    contextLength = model.optInt("context_length", 40960),
                    eosTokenIds = eos.ifEmpty { setOf(151645, 151643) },
                    numKeyValueHeads = decoder.optInt("num_key_value_heads", 8),
                    headSize = decoder.optInt("head_size", 128),
                    inputIdsName = inputs.optString("input_ids", "input_ids"),
                    attentionMaskName = inputs.optString("attention_mask", "attention_mask"),
                    positionIdsName = inputs.optString("position_ids", "position_ids"),
                    logitsName = outputs.optString("logits", "logits"),
                    pastKeyPattern = inputs.optString(
                        "past_key_names",
                        "past_key_values.%d.key",
                    ),
                    pastValuePattern = inputs.optString(
                        "past_value_names",
                        "past_key_values.%d.value",
                    ),
                    presentKeyPattern = outputs.optString(
                        "present_key_names",
                        "present.%d.key",
                    ),
                    presentValuePattern = outputs.optString(
                        "present_value_names",
                        "present.%d.value",
                    ),
                )
            }
        }
    }

    private companion object {
        /** Rewrites are short; VOICE.md budgets at most about 80 output tokens. */
        const val MAX_NEW_TOKENS = 120
        const val TEMPERATURE = 0.3

        fun longTensor(env: OrtEnvironment, values: List<Int>, shape: LongArray): OnnxTensor {
            val buffer = ByteBuffer.allocateDirect(values.size * Long.SIZE_BYTES)
                .order(ByteOrder.nativeOrder())
                .asLongBuffer()
            values.forEach { buffer.put(it.toLong()) }
            buffer.rewind()
            return OnnxTensor.createTensor(env, buffer, shape)
        }

        fun emptyPastTensor(env: OrtEnvironment, loaded: Loaded, name: String): OnnxTensor {
            val info = loaded.session.inputInfo[name]?.info as? TensorInfo
                ?: error("KV-cache input has no tensor info: $name")
            val shape = resolvePastShape(info, loaded.config)
            return when (info.type) {
                OnnxJavaType.FLOAT -> OnnxTensor.createTensor(
                    env,
                    FloatBuffer.allocate(0),
                    shape,
                )
                OnnxJavaType.FLOAT16, OnnxJavaType.BFLOAT16 -> OnnxTensor.createTensor(
                    env,
                    ShortBuffer.allocate(0),
                    shape,
                    info.type,
                )
                OnnxJavaType.INT8, OnnxJavaType.UINT8, OnnxJavaType.BOOL ->
                    OnnxTensor.createTensor(
                        env,
                        ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder()),
                        shape,
                        info.type,
                    )
                else -> error("unsupported KV-cache type ${info.type} for $name")
            }
        }

        fun resolvePastShape(info: TensorInfo, config: ModelConfig): LongArray {
            val shape = info.shape.copyOf()
            val names = runCatching { info.dimensionNames }.getOrNull()
            for (i in shape.indices) {
                val dimName = names?.getOrNull(i).orEmpty().lowercase()
                shape[i] = when {
                    dimName.contains("past") || dimName.contains("sequence") ||
                        dimName.contains("seq") -> 0
                    shape[i] > 0 -> shape[i]
                    dimName.contains("batch") || i == 0 -> 1
                    dimName.contains("key_value") || dimName.contains("kv") ->
                        config.numKeyValueHeads.toLong()
                    dimName.contains("head") -> config.headSize.toLong()
                    i == 1 -> config.numKeyValueHeads.toLong()
                    i == 2 -> 0
                    i == 3 -> config.headSize.toLong()
                    else -> 1
                }
            }
            return shape
        }

        fun auxiliaryTensor(
            env: OrtEnvironment,
            loaded: Loaded,
            name: String,
            pastLength: Int,
            stepSize: Int,
        ): OnnxTensor {
            val info = loaded.session.inputInfo[name]?.info as? TensorInfo
                ?: error("unsupported model input: $name")
            val values = when {
                name.contains("cache_position") ->
                    (pastLength until pastLength + stepSize).toList()
                name.contains("past") && name.contains("length") -> listOf(pastLength)
                name.contains("use_cache") -> listOf(1)
                else -> listOf(0)
            }
            val shape = info.shape.copyOf()
            for (i in shape.indices) {
                if (shape[i] <= 0) shape[i] = if (i == shape.lastIndex) values.size.toLong() else 1
            }
            val count = shape.fold(1L) { acc, dim -> acc * dim }.toInt()
            val padded = List(count) { values.getOrElse(it) { values.last() } }
            return when (info.type) {
                OnnxJavaType.INT64 -> longTensor(env, padded, shape)
                OnnxJavaType.INT32 -> {
                    val buffer = ByteBuffer.allocateDirect(count * Int.SIZE_BYTES)
                        .order(ByteOrder.nativeOrder())
                        .asIntBuffer()
                    padded.forEach { buffer.put(it) }
                    buffer.rewind()
                    OnnxTensor.createTensor(env, buffer, shape)
                }
                OnnxJavaType.BOOL, OnnxJavaType.INT8, OnnxJavaType.UINT8 -> {
                    val buffer = ByteBuffer.allocateDirect(count)
                        .order(ByteOrder.nativeOrder())
                    padded.forEach { buffer.put(it.toByte()) }
                    buffer.rewind()
                    OnnxTensor.createTensor(env, buffer, shape, info.type)
                }
                OnnxJavaType.FLOAT -> {
                    val buffer = ByteBuffer.allocateDirect(count * Float.SIZE_BYTES)
                        .order(ByteOrder.nativeOrder())
                        .asFloatBuffer()
                    padded.forEach { buffer.put(it.toFloat()) }
                    buffer.rewind()
                    OnnxTensor.createTensor(env, buffer, shape)
                }
                else -> error("unsupported model input $name of type ${info.type}")
            }
        }

        fun logitsRow(result: OrtSession.Result, name: String, stepSize: Int): FloatArray {
            val tensor = result.get(name).orElseThrow {
                IllegalStateException("missing output $name")
            } as OnnxTensor
            val buffer = tensor.floatBuffer
                ?: error("logits output is not floating point")
            val total = buffer.remaining()
            require(total % stepSize == 0 && total > 0) { "unexpected logits size $total" }
            val vocab = total / stepSize
            val row = FloatArray(vocab)
            buffer.position(total - vocab)
            buffer.get(row)
            return row
        }

    }
}

/** Temperature sampler for the decode loop; pure and unit-tested. */
internal object LlmSampler {
    fun sample(logits: FloatArray, temperature: Double, random: Random): Int {
        require(logits.isNotEmpty()) { "empty logits" }
        if (temperature <= 0.0) {
            return logits.indices.maxByOrNull { logits[it] } ?: 0
        }
        val max = logits.max()
        var sum = 0.0
        val weights = DoubleArray(logits.size)
        for (i in logits.indices) {
            val weight = exp(((logits[i] - max) / temperature).toDouble())
            weights[i] = if (weight.isFinite()) weight else 0.0
            sum += weights[i]
        }
        if (sum <= 0.0 || !sum.isFinite()) {
            return logits.indices.maxByOrNull { logits[it] } ?: 0
        }
        var draw = random.nextDouble() * sum
        for (i in weights.indices) {
            draw -= weights[i]
            if (draw <= 0.0) return i
        }
        return weights.lastIndex
    }
}
