// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
package app.nagisumi.voice.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class AudioRecorder {

    private val isRecordingFlag = AtomicBoolean(false)
    private var audioRecord: AudioRecord? = null
    private var recordJob: Job? = null
    private val pcmBuffer = ArrayList<Short>()
    private val bufferLock = Any()

    /** Smoothed-free input level 0..1 of the latest chunk, for the bubble's live animation only. */
    @Volatile
    var level: Float = 0f
        private set

    val isRecording: Boolean
        get() = isRecordingFlag.get()

    @SuppressLint("MissingPermission")
    fun start(
        scope: CoroutineScope,
        vadAutoStop: Boolean,
        tuning: AudioTuning = AudioTuning(),
        onAutoStop: () -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        if (!isRecordingFlag.compareAndSet(false, true)) return false

        val minBufBytes = AudioRecord.getMinBufferSize(
            WavEncoder.DEFAULT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes == AudioRecord.ERROR || minBufBytes == AudioRecord.ERROR_BAD_VALUE) {
            isRecordingFlag.set(false)
            onError("Microphone initialization failed (unsupported audio configuration).")
            return false
        }

        val bufferSizeBytes = (minBufBytes * 2).coerceAtLeast(4096)
        val recorder = createRecorder(bufferSizeBytes)
        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            isRecordingFlag.set(false)
            onError("Could not open microphone. Check microphone permission.")
            return false
        }

        synchronized(bufferLock) {
            pcmBuffer.clear()
        }

        audioRecord = recorder
        val vadDetector = if (vadAutoStop) EnergyVad.AutoStopDetector(energyThreshold = tuning.energyThreshold) else null

        try {
            recorder.startRecording()
        } catch (e: Exception) {
            recorder.release()
            audioRecord = null
            isRecordingFlag.set(false)
            onError("Failed to start recording: ${e.message ?: "unknown error"}")
            return false
        }

        recordJob = scope.launch(Dispatchers.IO) {
            val chunk = ShortArray(1600)
            var autoStopTriggered = false
            while (isActive && isRecordingFlag.get()) {
                val readCount = recorder.read(chunk, 0, chunk.size)
                if (readCount > 0) {
                    tuning.applyGain(chunk, readCount)
                    level = chunkLevel(chunk, readCount)
                    synchronized(bufferLock) {
                        for (i in 0 until readCount) {
                            pcmBuffer.add(chunk[i])
                        }
                    }
                    if (vadDetector != null && !autoStopTriggered) {
                        if (vadDetector.processChunk(chunk, readCount)) {
                            autoStopTriggered = true
                            onAutoStop()
                            break
                        }
                    }
                } else if (readCount < 0) {
                    break
                }
            }
        }
        return true
    }

    /**
     * Streams microphone audio as 20 ms frames (320 samples at 16 kHz mono PCM16).
     * Recording starts when collection begins and stops when the collector is
     * cancelled; the [AudioRecord] is released in `finally`. Emits nothing if the
     * microphone cannot be opened or another recording is already running.
     */
    @SuppressLint("MissingPermission")
    fun frames(tuning: AudioTuning = AudioTuning()): Flow<ShortArray> = flow {
        if (!isRecordingFlag.compareAndSet(false, true)) return@flow
        val minBufBytes = AudioRecord.getMinBufferSize(
            WavEncoder.DEFAULT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes == AudioRecord.ERROR || minBufBytes == AudioRecord.ERROR_BAD_VALUE) {
            isRecordingFlag.set(false)
            return@flow
        }
        val recorder = createRecorder((minBufBytes * 2).coerceAtLeast(4096))
        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            isRecordingFlag.set(false)
            return@flow
        }
        audioRecord = recorder
        try {
            recorder.startRecording()
            val frame = ShortArray(FRAME_SAMPLES)
            while (currentCoroutineContext().isActive && isRecordingFlag.get()) {
                var filled = 0
                while (filled < frame.size) {
                    val readCount = recorder.read(frame, filled, frame.size - filled)
                    if (readCount < 0) break
                    filled += readCount
                }
                if (filled == 0) break
                tuning.applyGain(frame, filled)
                level = chunkLevel(frame, filled)
                emit(frame.copyOf(filled))
                if (filled < frame.size) break
            }
        } finally {
            isRecordingFlag.set(false)
            try {
                recorder.stop()
            } catch (_: Exception) {
            }
            recorder.release()
            if (audioRecord === recorder) audioRecord = null
            level = 0f
        }
    }.flowOn(Dispatchers.IO)

    fun stopAndGetPcm(): ShortArray {
        if (!isRecordingFlag.compareAndSet(true, false)) return ShortArray(0)

        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        recordJob?.cancel()
        recordJob = null
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null

        level = 0f
        return synchronized(bufferLock) {
            val arr = ShortArray(pcmBuffer.size) { pcmBuffer[it] }
            pcmBuffer.clear()
            arr
        }
    }

    private fun chunkLevel(chunk: ShortArray, count: Int): Float {
        var sum = 0.0
        for (i in 0 until count) {
            val v = chunk[i].toDouble() / 32768.0
            sum += v * v
        }
        val rms = Math.sqrt(sum / count)
        return (rms * 7.0).toFloat().coerceIn(0f, 1f)
    }

    @SuppressLint("MissingPermission")
    private fun createRecorder(bufferSizeBytes: Int): AudioRecord? {
        val sources = listOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        for (source in sources) {
            val candidate = runCatching {
                AudioRecord(
                    source,
                    WavEncoder.DEFAULT_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSizeBytes
                )
            }.getOrNull()
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                return candidate
            }
            candidate?.release()
        }
        return null
    }

    companion object {
        /** Samples per [frames] emission: 20 ms at 16 kHz. */
        const val FRAME_SAMPLES = WavEncoder.DEFAULT_SAMPLE_RATE / 50
    }
}
