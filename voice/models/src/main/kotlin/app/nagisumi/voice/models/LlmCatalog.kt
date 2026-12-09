// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.models

/**
 * One file of an LLM model directory. [sha256] is null while the hash is not
 * pinned yet; the download then skips the check, logs the computed hash, and
 * the UI must show an "unverified" badge until the owner fills it in.
 */
data class LlmFile(
    val name: String,
    val url: String,
    /** Approximate size in bytes, for progress and the download prompt. */
    val bytes: Long,
    val sha256: String? = null,
)

/** A downloadable on-device LLM (ONNX Runtime GenAI layout), same shape as [ModelPack]. */
data class LlmModel(
    val id: String,
    val name: String,
    /** Hugging Face repository the files come from (Apache-2.0 Qwen3 exports). */
    val repo: String,
    val files: List<LlmFile>,
) {
    val downloadBytes: Long get() = files.sumOf { it.bytes }

    /** True only when every file hash is pinned; otherwise show "unverified". */
    val verified: Boolean get() = files.all { it.sha256 != null }
}

object LlmCatalog {
    private fun hf(repo: String, name: String, bytes: Long) =
        LlmFile(name, "https://huggingface.co/$repo/resolve/main/$name", bytes)

    /** Files every ORT GenAI export in the catalog ships, in download order. */
    private fun files(repo: String, dataBytes: Long): List<LlmFile> = listOf(
        hf(repo, "genai_config.json", 2_000),
        hf(repo, "model.onnx", 300_000),
        hf(repo, "model.onnx.data", dataBytes),
        hf(repo, "tokenizer.json", 11_400_000),
        hf(repo, "tokenizer_config.json", 1_000),
        hf(repo, "chat_template.jinja", 4_200),
    )

    val all: List<LlmModel> = listOf(
        LlmModel(
            id = "qwen3-0.6b-int4",
            name = "Qwen3 0.6B (int4)",
            repo = "JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx",
            files = files("JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx", 1_020_000_000),
        ),
        LlmModel(
            id = "qwen3-1.7b-int4",
            name = "Qwen3 1.7B (int4)",
            repo = "usmichael/qwen3-1.7b-onnx-int4-v2",
            files = files("usmichael/qwen3-1.7b-onnx-int4-v2", 979_000_000),
        ),
    )

    fun find(id: String?): LlmModel? = all.firstOrNull { it.id == id }
}
