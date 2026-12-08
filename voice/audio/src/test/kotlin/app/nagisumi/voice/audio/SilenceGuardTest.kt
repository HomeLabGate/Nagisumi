// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SilenceGuardTest {

    @Test
    fun pureSilence_hasNoSpeech() {
        val silence = ShortArray(16_000) // 1 second of pure silence
        val eval = SilenceGuard.evaluate(silence)
        assertFalse(eval.hasSpeech)
        assertEquals(0, eval.trimmedSamples.size)
    }

    @Test
    fun speechUnder300Ms_isDropped() {
        // 160 ms loud blip (below 300 ms minimum)
        val shortBlip = ShortArray(16_000)
        for (i in 4_000 until 6_560) {
            shortBlip[i] = 2_500
        }

        val eval = SilenceGuard.evaluate(shortBlip)
        assertFalse(eval.hasSpeech)
        assertTrue(eval.speechDurationMs < SilenceGuard.MIN_SPEECH_DURATION_MS)
    }

    @Test
    fun speechAboveThresholdAnd300Ms_trimsSilence() {
        // 0.5s silence + 0.5s speech + 0.5s silence at 16 kHz
        val samples = ShortArray(24_000)
        for (i in 8_000 until 16_000) {
            samples[i] = 2_500
        }

        val eval = SilenceGuard.evaluate(samples)
        assertTrue(eval.hasSpeech)
        assertTrue(eval.speechDurationMs >= 480)
        assertTrue(eval.trimmedSamples.size < samples.size)
    }
}
