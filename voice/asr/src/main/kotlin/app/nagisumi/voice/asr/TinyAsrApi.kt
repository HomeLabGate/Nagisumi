// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

/**
 * The tinyasr calls [TinyAsrSpeechEngine] needs, behind an interface so the
 * engine is testable on the JVM with a fake. [NativeTinyAsrApi] is the real one.
 * Handles are opaque native pointers; 0 means none. Calls for one handle must
 * stay on one thread (tinyasr objects are not thread-safe).
 */
interface TinyAsrApi {
    val isAvailable: Boolean

    /** Why the native library did not load, when [isAvailable] is false. */
    val loadError: String?

    /** Pins the calling thread to the big cores; returns how many (0: unknown). */
    fun pinBigCores(): Int

    /** Loads a pack and the VAD from files. Throws IOException with the reason. */
    fun load(asrPath: String, vadPath: String, threads: Int): Long

    fun free(handle: Long)

    /** Starts a live session; [langs] is comma-separated codes, [beam] 1 is greedy. */
    fun sessionNew(handle: Long, langs: String, beam: Int, lowCpu: Boolean): Long

    /** Pushes 16 kHz mono float samples; returns the JSON array of events. */
    fun sessionPush(session: Long, pcm: FloatArray): String

    /** Ends the audio; returns the final JSON array of events. */
    fun sessionFinish(session: Long): String

    fun sessionFree(session: Long)

    /** Whole recording; returns "<language>\n[{word}, ...]". */
    fun transcribe(handle: Long, pcm: FloatArray, langs: String?, beam: Int): String
}

/** [TinyAsrApi] over the JNI layer in [TinyAsrNative]. */
object NativeTinyAsrApi : TinyAsrApi {
    override val isAvailable: Boolean get() = TinyAsrNative.isAvailable
    override val loadError: String? get() = TinyAsrNative.loadError

    override fun pinBigCores(): Int = TinyAsrNative.nativePinBigCores()

    override fun load(asrPath: String, vadPath: String, threads: Int): Long =
        TinyAsrNative.nativeLoad(asrPath, vadPath, threads)

    override fun free(handle: Long) = TinyAsrNative.nativeFree(handle)

    override fun sessionNew(handle: Long, langs: String, beam: Int, lowCpu: Boolean): Long =
        TinyAsrNative.nativeSessionNew(handle, langs, beam, lowCpu)

    override fun sessionPush(session: Long, pcm: FloatArray): String =
        TinyAsrNative.nativeSessionPush(session, pcm)

    override fun sessionFinish(session: Long): String =
        TinyAsrNative.nativeSessionFinish(session)

    override fun sessionFree(session: Long) = TinyAsrNative.nativeSessionFree(session)

    override fun transcribe(handle: Long, pcm: FloatArray, langs: String?, beam: Int): String =
        TinyAsrNative.nativeTranscribe(handle, pcm, langs, beam)
}
