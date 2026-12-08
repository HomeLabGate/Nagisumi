// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.asr

import app.nagisumi.voice.audio.Pcm16
import app.nagisumi.voice.models.ModelPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Loads the real JNI library and a real pack, and transcribes a WAV. Opt-in: skipped
 * unless scripts/asr-host-smoke.sh passes -Dnagisumi.asr.hostLibDir,
 * -Dnagisumi.asr.models and -Dnagisumi.asr.wav, so the normal test run skips it.
 */
class TinyAsrHostSmokeTest {
    @Test
    fun loadsLibraryAndTranscribes() {
        val models = System.getProperty("nagisumi.asr.models").orEmpty()
        val wav = System.getProperty("nagisumi.asr.wav").orEmpty()
        assumeTrue(models.isNotEmpty() && wav.isNotEmpty())

        assertNull(TinyAsrNative.loadError)
        assertEquals(ModelPacks.LIBRARY_VERSION, TinyAsrNative.nativeVersion())
        val pack = File(models).listFiles { f -> f.name.endsWith(".tzf") }!!.sorted().first()
        val handle = TinyAsrNative.nativeLoad(pack.path, File(models, "silero_vad.onnx").path, 1)
        try {
            val langs = TinyAsrNative.nativeLanguages(handle).toList()
            assertTrue(langs.isNotEmpty())
            val (lang, text) = AsrText.parse(
                TinyAsrNative.nativeTranscribe(
                    handle,
                    Pcm16.wavToFloats(File(wav).readBytes()),
                    null,
                    0,
                ),
            )
            println("tinyasr ${pack.name} $langs -> [$lang] $text")
            assertTrue(lang in langs)
            assertTrue(text.isNotBlank())
        } finally {
            TinyAsrNative.nativeFree(handle)
        }
    }
}
