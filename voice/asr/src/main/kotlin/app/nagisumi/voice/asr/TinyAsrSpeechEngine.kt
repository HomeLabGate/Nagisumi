// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import app.nagisumi.core.common.Outcome
import app.nagisumi.voice.audio.Pcm16
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.models.PackStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.Executors

/**
 * On-device engine over tinyasr live sessions. All native calls run on one
 * dedicated thread pinned to the big cores, and at most one pack stays loaded:
 * [prepare] with another pack frees the previous one first.
 */
class TinyAsrSpeechEngine(
    private val store: PackStore,
    private val packId: String,
    private val api: TinyAsrApi = NativeTinyAsrApi,
    private val beam: Int = 1,
    private val lowCpu: Boolean = false,
) : SpeechEngine {

    override val id: String = ID

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "tinyasr").apply { isDaemon = true }
    }
    private val dispatcher = executor.asCoroutineDispatcher()
    private val loadMutex = Mutex()

    // Guarded by loadMutex, except reads of the volatile pair for a session snapshot.
    @Volatile private var handle: Long = 0
    @Volatile private var loadedPackId: String? = null
    private var activeSessions = 0
    private var releasePending = false

    override suspend fun prepare(): Outcome<Unit> {
        if (!api.isAvailable) {
            val why = api.loadError ?: "native library missing"
            return Outcome.Err(IOException(why), "On-device speech is unavailable: $why")
        }
        val pack = ModelPacks.all.firstOrNull { it.id == packId }
            ?: return Outcome.Err(
                IllegalArgumentException("Unknown pack $packId"),
                "Unknown language pack.",
            )
        if (!store.isInstalled(pack)) {
            return Outcome.Err(
                IOException("Pack $packId is not installed"),
                "The language pack is not downloaded yet.",
            )
        }
        return loadMutex.withLock {
            if (handle != 0L && loadedPackId == packId) return Outcome.Ok(Unit)
            try {
                withContext(dispatcher) {
                    val bigCores = api.pinBigCores()
                    freeLocked()
                    handle = api.load(
                        store.packFile(pack).path,
                        store.vadFile.path,
                        bigCores.coerceAtLeast(1),
                    )
                    loadedPackId = packId
                    releasePending = false
                }
                if (handle == 0L) {
                    Outcome.Err(IOException("tinyasr_load returned 0"), "The pack failed to load.")
                } else {
                    Outcome.Ok(Unit)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handle = 0
                loadedPackId = null
                Outcome.Err(e, e.message ?: "The pack failed to load.")
            }
        }
    }

    override fun transcribe(frames: Flow<ShortArray>): Flow<AsrEvent> = channelFlow {
        when (val prepared = prepare()) {
            is Outcome.Err -> {
                send(AsrEvent.Error(prepared.message))
                return@channelFlow
            }
            is Outcome.Ok -> Unit
        }
        val models = handle
        // Native calls stay on the pinned thread; frame collection joins them there.
        val job = launch(dispatcher) { runSession(models, frames) }
        job.join()
    }

    private suspend fun ProducerScope<AsrEvent>.runSession(
        models: Long,
        frames: Flow<ShortArray>,
    ) {
        val session = api.sessionNew(models, LANGS, beam, lowCpu)
        if (session == 0L) {
            send(AsrEvent.Error("Could not start the speech session."))
            return
        }
        synchronized(this@TinyAsrSpeechEngine) { activeSessions++ }
        val committed = ArrayList<String>()
        try {
            val buffer = ArrayList<Short>(BLOCK_SAMPLES * 2)
            frames.collect { frame ->
                frame.forEach { buffer.add(it) }
                while (buffer.size >= BLOCK_SAMPLES) {
                    val block = ShortArray(BLOCK_SAMPLES) { buffer[it] }
                    buffer.subList(0, BLOCK_SAMPLES).clear()
                    emitEvents(api.sessionPush(session, Pcm16.toFloats(block)), committed)
                }
            }
            if (buffer.isNotEmpty()) {
                val rest = ShortArray(buffer.size) { buffer[it] }
                emitEvents(api.sessionPush(session, Pcm16.toFloats(rest)), committed)
            }
            emitEvents(api.sessionFinish(session), committed)
            send(AsrEvent.Final(joinCommitted(committed)))
        } catch (e: CancellationException) {
            // Stop still finishes the session natively; its events go nowhere.
            runCatching { api.sessionFinish(session) }
            throw e
        } finally {
            api.sessionFree(session)
            val freeNow = synchronized(this@TinyAsrSpeechEngine) {
                activeSessions--
                releasePending && activeSessions == 0
            }
            if (freeNow) {
                withContext(NonCancellable) {
                    loadMutex.withLock { withContext(dispatcher) { freeLocked() } }
                }
            }
        }
    }

    private suspend fun ProducerScope<AsrEvent>.emitEvents(
        eventsJson: String,
        committed: MutableList<String>,
    ) {
        for (event in SessionEvents.parse(eventsJson)) {
            when (event) {
                is TinyEvent.Commit -> {
                    val text = AsrText.join(event.words)
                    if (text.isNotEmpty()) {
                        committed.add(text)
                        send(AsrEvent.Commit(text))
                    }
                }
                // No AsrEvent can replace committed text; Final carries the result.
                is TinyEvent.Replace -> {
                    committed.clear()
                    AsrText.join(event.words).takeIf { it.isNotEmpty() }?.let { committed.add(it) }
                }
                is TinyEvent.Partial -> {
                    val text = AsrText.join(event.open + event.tail)
                    if (text.isNotEmpty()) send(AsrEvent.Partial(text))
                }
                is TinyEvent.Language -> Unit
                is TinyEvent.Eou -> send(AsrEvent.EndOfTurn(event.p))
            }
        }
    }

    /** Whole-recording transcription (benchmark, command mode), via 075a's path. */
    suspend fun transcribeWav(wav: ByteArray, beam: Int): Outcome<String> {
        when (val prepared = prepare()) {
            is Outcome.Err -> return prepared
            is Outcome.Ok -> Unit
        }
        return try {
            val text = withContext(dispatcher) {
                val result = api.transcribe(handle, Pcm16.wavToFloats(wav), LANGS, beam)
                AsrText.parse(result).second
            }
            Outcome.Ok(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Err(e, e.message ?: "Transcription failed.")
        }
    }

    override fun release() {
        val freeNow = synchronized(this) {
            if (activeSessions > 0) {
                releasePending = true
                false
            } else {
                true
            }
        }
        if (freeNow) executor.execute { freeLocked() }
    }

    /** Frees the loaded pack. Call only on [dispatcher] with no session running. */
    private fun freeLocked() {
        if (handle != 0L) api.free(handle)
        handle = 0
        loadedPackId = null
        releasePending = false
    }

    private fun joinCommitted(parts: List<String>): String {
        val sb = StringBuilder()
        for (part in parts) {
            if (part.isEmpty()) continue
            if (sb.isNotEmpty() && !sb.endsWith("\n") && !part.startsWith("\n")) sb.append(' ')
            sb.append(part)
        }
        return sb.toString().trim()
    }

    companion object {
        const val ID = "tinyasr"
        private const val LANGS = "en"

        /** ~100 ms of 16 kHz audio; incoming frames are 20 ms. */
        private const val BLOCK_SAMPLES = 1600
    }
}
