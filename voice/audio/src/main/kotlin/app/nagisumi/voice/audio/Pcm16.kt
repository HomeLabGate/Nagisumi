// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** PCM16 sample helpers for the on-device ASR engine, which consumes float samples. */
object Pcm16 {

    /** Converts PCM16 samples to floats in -1..1 by dividing by 32768. */
    fun toFloats(samples: ShortArray): FloatArray =
        FloatArray(samples.size) { samples[it] / 32768f }

    /**
     * Reads the PCM16 data chunk of a WAV file as floats. Walks the chunks to find
     * "data", in case the header is not the plain 44 bytes. Pure, no Android types.
     */
    fun wavToFloats(wav: ByteArray): FloatArray {
        var offset = 12
        var dataStart = 44
        var dataLen = wav.size - 44
        while (offset + 8 <= wav.size) {
            val id = String(wav, offset, 4, Charsets.US_ASCII)
            val len = ByteBuffer.wrap(wav, offset + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (id == "data") {
                dataStart = offset + 8
                dataLen = minOf(len, wav.size - dataStart)
                break
            }
            offset += 8 + len
        }
        if (dataLen <= 0) return FloatArray(0)
        val shorts = ByteBuffer.wrap(wav, dataStart, dataLen)
            .order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return FloatArray(shorts.remaining()) { shorts.get(it) / 32768f }
    }
}
