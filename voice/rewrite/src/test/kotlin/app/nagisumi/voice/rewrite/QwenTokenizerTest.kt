// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite

import app.nagisumi.voice.rewrite.llm.LlmSampler
import app.nagisumi.voice.rewrite.llm.QwenTokenizer
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class QwenTokenizerTest {
    private val tokenizer = QwenTokenizer.fromJson(
        """
        {
          "added_tokens": [
            {"id": 100, "content": "<|im_start|>", "special": true},
            {"id": 101, "content": "<|im_end|>", "special": true}
          ],
          "pre_tokenizer": {
            "type": "Sequence",
            "pretokenizers": [
              {
                "type": "Split",
                "pattern": {"String": "\\S+|\\s+"},
                "behavior": "Isolated",
                "invert": false
              },
              {"type": "ByteLevel", "add_prefix_space": false, "trim_offsets": false}
            ]
          },
          "model": {
            "type": "BPE",
            "vocab": {
              "H": 1, "e": 2, "l": 3, "o": 4, "x": 5, "Ġ": 6,
              "He": 7, "Hel": 8, "Hell": 9, "Hello": 10
            },
            "merges": ["H e", "He l", "Hel l", "Hell o"]
          }
        }
        """.trimIndent(),
    )

    @Test
    fun `encodes added tokens and byte level bpe`() {
        assertEquals(
            listOf(100, 10, 6, 5, 101),
            tokenizer.encode("<|im_start|>Hello x<|im_end|>"),
        )
    }

    @Test
    fun `decodes skipping special tokens`() {
        assertEquals("Hello x", tokenizer.decode(listOf(100, 10, 6, 5, 101)))
        assertEquals(
            "<|im_start|>Hello x<|im_end|>",
            tokenizer.decode(listOf(100, 10, 6, 5, 101), skipSpecial = false),
        )
    }

    @Test
    fun `sampler is greedy at zero temperature and seeded otherwise`() {
        val logits = floatArrayOf(0f, 3f, 1f)
        assertEquals(1, LlmSampler.sample(logits, 0.0, Random(1)))
        assertEquals(
            LlmSampler.sample(logits, 0.3, Random(42)),
            LlmSampler.sample(logits, 0.3, Random(42)),
        )
    }
}
