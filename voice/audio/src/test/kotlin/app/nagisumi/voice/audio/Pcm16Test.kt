// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class Pcm16Test {

    @Test
    fun toFloats_dividesBy32768() {
        val floats = Pcm16.toFloats(shortArrayOf(0, 16384, -16384, Short.MAX_VALUE, Short.MIN_VALUE))
        assertArrayEquals(
            floatArrayOf(0f, 0.5f, -0.5f, Short.MAX_VALUE / 32768f, -1f),
            floats,
            0f,
        )
        assertEquals(0, Pcm16.toFloats(ShortArray(0)).size)
    }

    @Test
    fun wavToFloats_readsDataChunk() {
        val samples = shortArrayOf(0, 16384, -32768, 8192)
        val wav = WavEncoder.encodePcm16ToWav(samples)
        assertArrayEquals(floatArrayOf(0f, 0.5f, -1f, 0.25f), Pcm16.wavToFloats(wav), 0f)
    }

    @Test
    fun wavToFloats_walksExtraChunksBeforeData() {
        val samples = shortArrayOf(16384, -16384)
        val plain = WavEncoder.encodePcm16ToWav(samples)
        // Insert a 6-byte JUNK chunk (8-byte header + 6 bytes) before the data chunk.
        val junk = byteArrayOf(
            'J'.code.toByte(), 'U'.code.toByte(), 'N'.code.toByte(), 'K'.code.toByte(),
            6, 0, 0, 0, 1, 2, 3, 4, 5, 6,
        )
        val wav = plain.copyOfRange(0, 36) + junk + plain.copyOfRange(36, plain.size)
        assertArrayEquals(floatArrayOf(0.5f, -0.5f), Pcm16.wavToFloats(wav), 0f)
    }

    @Test
    fun wavToFloats_emptyForNoData() {
        assertEquals(0, Pcm16.wavToFloats(ByteArray(0)).size)
        assertEquals(0, Pcm16.wavToFloats(WavEncoder.encodePcm16ToWav(ShortArray(0))).size)
    }
}
