// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.models

/**
 * One file of an LLM model directory. [sha256] is the pinned SHA-256 of the
 * file at the model's pinned Hugging Face revision; [VerifiedDownloader]
 * refuses the download when the computed hash differs.
 */
data class LlmFile(
    val name: String,
    val url: String,
    /** Exact size in bytes, for progress and the download prompt. */
    val bytes: Long,
    val sha256: String,
)

/** A downloadable on-device LLM (ONNX Runtime GenAI layout), same shape as [ModelPack]. */
data class LlmModel(
    val id: String,
    val name: String,
    /** Hugging Face repository the files come from (Apache-2.0 Qwen3 exports). */
    val repo: String,
    /** Pinned Hugging Face commit the file URLs and hashes belong to. */
    val revision: String,
    val files: List<LlmFile>,
) {
    val downloadBytes: Long get() = files.sumOf { it.bytes }

    /** True when every file carries a well-formed pinned SHA-256. */
    val verified: Boolean get() = files.all { SHA256.matches(it.sha256) }

    private companion object {
        val SHA256 = Regex("[0-9a-f]{64}")
    }
}

object LlmCatalog {
    private fun hf(
        repo: String,
        revision: String,
        name: String,
        bytes: Long,
        sha256: String,
    ) = LlmFile(name, "https://huggingface.co/$repo/resolve/$revision/$name", bytes, sha256)

    val all: List<LlmModel> = listOf(
        LlmModel(
            id = "qwen3-0.6b-int4",
            name = "Qwen3 0.6B (int4)",
            repo = "JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx",
            revision = "42e65089e1cc98d7be1f7cf031ba79372702f762",
            files = listOf(
                hf(
                    "JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx",
                    "42e65089e1cc98d7be1f7cf031ba79372702f762",
                    "genai_config.json",
                    1_520,
                    "67348085a5b994a6b6d94e56e395e675d8ef4732c3c46ff75de30a541489fd3f",
                ),
                hf(
                    "JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx",
                    "42e65089e1cc98d7be1f7cf031ba79372702f762",
                    "model.onnx",
                    297_334,
                    "2a0503f8613caa96d0cbcf74f248aecac5f0da1c64b55a765cec7b7118f4dde5",
                ),
                hf(
                    "JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx",
                    "42e65089e1cc98d7be1f7cf031ba79372702f762",
                    "model.onnx.data",
                    1_016_070_144,
                    "43ea4a553800251cd2f74505a7a4140f4e19be78bad27e343425ab9dd420608c",
                ),
                hf(
                    "JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx",
                    "42e65089e1cc98d7be1f7cf031ba79372702f762",
                    "tokenizer.json",
                    11_422_650,
                    "be75606093db2094d7cd20f3c2f385c212750648bd6ea4fb2bf507a6a4c55506",
                ),
                hf(
                    "JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx",
                    "42e65089e1cc98d7be1f7cf031ba79372702f762",
                    "tokenizer_config.json",
                    693,
                    "f58c7762b30f3571a35edcaba0664fd13de830f55a722a074a0be329dcef1951",
                ),
                hf(
                    "JamshaidF/qwen3-0.6b-instruct-cpu-int4-onnx",
                    "42e65089e1cc98d7be1f7cf031ba79372702f762",
                    "chat_template.jinja",
                    4_168,
                    "a55ee1b1660128b7098723e0abcd92caa0788061051c62d51cbe87d9cf1974d8",
                ),
            ),
        ),
        LlmModel(
            id = "qwen3-1.7b-int4",
            name = "Qwen3 1.7B (int4)",
            repo = "usmichael/qwen3-1.7b-onnx-int4-v2",
            revision = "e8aa6ef05a1b08da982f87fc1cc559de616fe27e",
            files = listOf(
                hf(
                    "usmichael/qwen3-1.7b-onnx-int4-v2",
                    "e8aa6ef05a1b08da982f87fc1cc559de616fe27e",
                    "genai_config.json",
                    1_557,
                    "0e4182f8e54eeccbb2df522a56df2125ea1c3b2f17f2805174009c6af3be07ed",
                ),
                hf(
                    "usmichael/qwen3-1.7b-onnx-int4-v2",
                    "e8aa6ef05a1b08da982f87fc1cc559de616fe27e",
                    "model.onnx",
                    295_942,
                    "516301a2870feffd9ac9dc09e3419675a7edb9b47d7ae805705699f87feaa452",
                ),
                hf(
                    "usmichael/qwen3-1.7b-onnx-int4-v2",
                    "e8aa6ef05a1b08da982f87fc1cc559de616fe27e",
                    "model.onnx.data",
                    978_518_016,
                    "132abc089e0d31ccbf3937c39871fff42302299d71d2f33548e5fe3bb7ec3346",
                ),
                hf(
                    "usmichael/qwen3-1.7b-onnx-int4-v2",
                    "e8aa6ef05a1b08da982f87fc1cc559de616fe27e",
                    "tokenizer.json",
                    11_422_650,
                    "be75606093db2094d7cd20f3c2f385c212750648bd6ea4fb2bf507a6a4c55506",
                ),
                hf(
                    "usmichael/qwen3-1.7b-onnx-int4-v2",
                    "e8aa6ef05a1b08da982f87fc1cc559de616fe27e",
                    "tokenizer_config.json",
                    693,
                    "f58c7762b30f3571a35edcaba0664fd13de830f55a722a074a0be329dcef1951",
                ),
                hf(
                    "usmichael/qwen3-1.7b-onnx-int4-v2",
                    "e8aa6ef05a1b08da982f87fc1cc559de616fe27e",
                    "chat_template.jinja",
                    4_168,
                    "a55ee1b1660128b7098723e0abcd92caa0788061051c62d51cbe87d9cf1974d8",
                ),
            ),
        ),
    )

    fun find(id: String?): LlmModel? = all.firstOrNull { it.id == id }
}
