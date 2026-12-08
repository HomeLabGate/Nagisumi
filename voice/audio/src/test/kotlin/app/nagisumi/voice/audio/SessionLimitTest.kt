// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.audio

import app.nagisumi.voice.audio.SessionLimit.Phase
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionLimitTest {
    @Test fun defaultIsFiveMinutesWarnAtFour() {
        assertEquals(300, SessionLimit.DEFAULT_SECONDS)
        assertEquals(240, SessionLimit.warnAtSeconds(300))
    }

    @Test fun phasesFollowElapsedTime() {
        assertEquals(Phase.OK, SessionLimit.phase(10, 300))
        assertEquals(Phase.OK, SessionLimit.phase(239, 300))
        assertEquals(Phase.WARN, SessionLimit.phase(240, 300))
        assertEquals(Phase.WARN, SessionLimit.phase(299, 300))
        assertEquals(Phase.STOP, SessionLimit.phase(300, 300))
        assertEquals(Phase.STOP, SessionLimit.phase(900, 300))
    }

    @Test fun shortLimitsWarnAtThreeQuarters() = assertEquals(45, SessionLimit.warnAtSeconds(60))

    @Test fun limitIsClamped() {
        assertEquals(SessionLimit.MIN_SECONDS, SessionLimit.sanitize(5))
        assertEquals(SessionLimit.MAX_SECONDS, SessionLimit.sanitize(10_000))
    }

    @Test fun formatsMinutesAndSeconds() {
        assertEquals("5:00", SessionLimit.format(300))
        assertEquals("0:45", SessionLimit.format(45))
        assertEquals("1:05", SessionLimit.format(65))
    }

    @Test fun readTimeoutGrowsWithAudioAndIsCapped() {
        val short = WavEncoder.createSilenceWav(1_000).size
        val long = WavEncoder.createSilenceWav(300_000).size
        assertEquals(45_000L + 1_500L, SessionLimit.readTimeoutMs(short))
        assertEquals(240_000L, SessionLimit.readTimeoutMs(long).coerceAtMost(240_000L))
        assert(SessionLimit.readTimeoutMs(long) > SessionLimit.readTimeoutMs(short))
        assertEquals(240_000L, SessionLimit.readTimeoutMs(10_000_000))
    }

}
