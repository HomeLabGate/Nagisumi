// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.drawer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSearchGenerationTest {
    @Test
    fun aClosedOrSupersededRecordingCannotPublishIntoSearch() {
        val generation = VoiceSearchGeneration()
        val closing = generation.start()
        assertTrue(generation.accepts(closing))
        generation.invalidate()
        assertFalse(generation.accepts(closing))
        val current = generation.start()
        assertFalse(generation.accepts(closing))
        assertTrue(generation.accepts(current))
        generation.start()
        assertFalse(generation.accepts(current))
    }
}
