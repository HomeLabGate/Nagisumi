// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmCatalogTest {
    @Test
    fun `catalog has both qwen3 sizes with genai files`() {
        assertEquals(listOf("qwen3-0.6b-int4", "qwen3-1.7b-int4"), LlmCatalog.all.map { it.id })
        for (model in LlmCatalog.all) {
            val names = model.files.map { it.name }
            val required = listOf("genai_config.json", "model.onnx", "model.onnx.data")
            assertTrue(names.containsAll(required))
            val prefix = "https://huggingface.co/${model.repo}/"
            assertTrue(model.files.all { it.url.startsWith(prefix) })
            assertTrue(model.downloadBytes > 900_000_000)
        }
    }

    @Test
    fun `unpinned hashes read as unverified`() {
        assertTrue(LlmCatalog.all.none { it.verified })
        val pinned = LlmCatalog.all.first().copy(
            files = LlmCatalog.all.first().files.map { it.copy(sha256 = "abc") },
        )
        assertTrue(pinned.verified)
        assertFalse(LlmCatalog.find("nope")?.verified ?: false)
    }
}
