// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.asr

/**
 * JNI entry points of libnagisumi_asr.so (voice/asr/src/main/cpp/nagisumi_asr.c), a thin
 * layer over tinyasr's C API. The library is absent in builds made with
 * `-Pnagisumi.skipNative=true`; [isAvailable] is false then and the on-device engine
 * reports itself unavailable.
 */
object TinyAsrNative {
    /** Null when the native library loaded; otherwise why it did not. */
    val loadError: String? by lazy {
        try {
            System.loadLibrary("nagisumi_asr")
            null
        } catch (e: Throwable) {
            e.message ?: e.javaClass.simpleName
        }
    }

    val isAvailable: Boolean get() = loadError == null

    @JvmStatic external fun nativeVersion(): Int

    /** Loads a pack and the VAD from files. Throws IOException with the reason on failure. */
    @JvmStatic external fun nativeLoad(asrPath: String, vadPath: String, threads: Int): Long

    @JvmStatic external fun nativeFree(handle: Long)

    @JvmStatic external fun nativeLanguages(handle: Long): Array<String>

    /** Pins the calling thread to the big cores; returns how many (0: unknown). */
    @JvmStatic external fun nativePinBigCores(): Int

    /** Returns "<language>\n[{\"text\":..,\"start\":..,\"end\":..,\"join\":true?}, ...]". */
    @JvmStatic
    external fun nativeTranscribe(handle: Long, pcm: FloatArray, langs: String?, beam: Int): String

    /**
     * Starts a live session on a loaded pack. [langs] is comma-separated codes
     * ("en"), [beam] 1 is greedy (lowest latency). Returns 0 on failure.
     */
    @JvmStatic
    external fun nativeSessionNew(handle: Long, langs: String, beam: Int, lowCpu: Boolean): Long

    /** Pushes 16 kHz mono float samples; returns the JSON array of session events. */
    @JvmStatic external fun nativeSessionPush(session: Long, pcm: FloatArray): String

    /** Ends the audio; returns the final JSON array of session events. */
    @JvmStatic external fun nativeSessionFinish(session: Long): String

    @JvmStatic external fun nativeSessionFree(session: Long)
}
