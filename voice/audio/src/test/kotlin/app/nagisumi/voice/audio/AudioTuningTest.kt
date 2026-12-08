// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTuningTest {
    @Test fun defaultsKeepTheOldBehaviour() {
        assertEquals(EnergyVad.DEFAULT_ENERGY_THRESHOLD, AudioTuning().energyThreshold, 1e-6)
        val s = shortArrayOf(100, -200, 300)
        AudioTuning().applyGain(s)
        assertEquals(listOf<Short>(100, -200, 300), s.toList())
    }

    @Test fun higherSensitivityLowersThreshold() {
        assertTrue(AudioTuning(100, 100).energyThreshold < AudioTuning(100, 50).energyThreshold)
        assertTrue(AudioTuning(100, 0).energyThreshold > AudioTuning(100, 50).energyThreshold)
        assertEquals(87.5, AudioTuning(100, 100).energyThreshold, 1e-6)
    }

    @Test fun gainScalesAndClips() {
        val s = shortArrayOf(1000, -1000, 20000, -20000)
        AudioTuning(300, 50).applyGain(s)
        assertEquals(listOf<Short>(3000, -3000, Short.MAX_VALUE, Short.MIN_VALUE), s.toList())
    }

    @Test fun gainOnlyTouchesCountSamples() {
        val s = shortArrayOf(100, 100, 100)
        AudioTuning(200, 50).applyGain(s, 2)
        assertEquals(listOf<Short>(200, 200, 100), s.toList())
    }

    @Test fun valuesAreClamped() {
        assertEquals(AudioTuning(400, 100), AudioTuning(9999, 500).sanitized())
        assertEquals(AudioTuning(100, 0), AudioTuning(1, -5).sanitized())
    }

    @Test fun quietSpeechIsDetectedOnlyWithHigherSensitivity() {
        // 1 s of a tone with RMS around 200: below the default 350 threshold.
        val quiet = ShortArray(16_000) { i -> (283 * Math.sin(i * 0.2)).toInt().toShort() }
        assertFalse(SilenceGuard.evaluate(quiet).hasSpeech)
        assertTrue(SilenceGuard.evaluate(quiet, energyThreshold = AudioTuning(100, 80).energyThreshold).hasSpeech)
    }

}
