// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player.fullplayer

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.SurfaceView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.nagisumi.player.AppContainer
import app.nagisumi.player.R
import app.nagisumi.core.playback.ui.components.HOLD_SPEED
import app.nagisumi.core.servers.remote.fs.RemotePaths
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.interfaces.IVLCVout
import java.io.Closeable
import java.io.File

/** Reported by libVLC for the current video: buffer size, visible part and sample aspect ratio. */
data class VideoLayout(val w: Int, val h: Int, val visW: Int, val visH: Int, val sarNum: Int, val sarDen: Int)

/**
 * The full player's playback engine (libVLC). One per process so playback can continue in the
 * background service after the activity goes away. All calls on the main thread.
 */
class VlcEngine private constructor(private val app: Context, private val container: AppContainer) {
    companion object {
        @Volatile private var instance: VlcEngine? = null
        fun get(ctx: Context, container: AppContainer): VlcEngine =
            instance ?: synchronized(this) { instance ?: VlcEngine(ctx.applicationContext, container).also { instance = it } }
        fun peek(): VlcEngine? = instance

        /** Loading the native libraries fails on CPUs we don't ship (x86). */
        fun available(): Boolean = runCatching { System.loadLibrary("c++_shared"); System.loadLibrary("vlc"); System.loadLibrary("vlcjni"); true }.getOrDefault(false)

        @Volatile private var fontWarmup: Deferred<Boolean>? = null

        /**
         * libVLC's freetype renderer has fontconfig scan every system font the first
         * time a video output is created, blocking playback for tens of seconds on a
         * fresh install (about 26 s on the A54). The scan leaves a cache under
         * libVLC's home (`app_vlc/.cache/fontconfig`) and later starts reuse it, so
         * build it once, in the background at app start, while there is no cache.
         * libvlc-all 3.7.7 exposes this as [LibVLC.buildFontCache]; subtitles keep
         * working, unlike disabling the text renderer. A system update that changes
         * the fonts can still leave a stale cache that libVLC rebuilds at the next
         * first video, as before.
         */
        fun warmFontCache(ctx: Context, scope: CoroutineScope) {
            if (fontWarmup != null) return
            val app = ctx.applicationContext
            val cache = File(app.getDir("vlc", Context.MODE_PRIVATE), ".cache/fontconfig")
            if (cache.listFiles()?.isNotEmpty() == true) return
            synchronized(this) {
                if (fontWarmup != null) return
                fontWarmup = scope.async(Dispatchers.IO) {
                    if (!available()) return@async false
                    val started = android.os.SystemClock.elapsedRealtime()
                    val ok = runCatching {
                        val lib = LibVLC(app)
                        try { lib.buildFontCache() } finally { lib.release() }
                    }.getOrDefault(false)
                    val took = android.os.SystemClock.elapsedRealtime() - started
                    android.util.Log.d("SbPlayer", "font cache warmup ok=$ok took=${took}ms")
                    ok
                }
            }
        }

        /** The in-flight warmup, if any; playback waits for it rather than scanning twice. */
        internal fun pendingFontWarmup(): Deferred<Boolean>? = fontWarmup
    }

    val prefs = PlayerPrefs(app)
    internal val bookmarks = VideoBookmarkStore(app)
    internal data class BookmarkTicket(val revision: Long, val source: BookmarkSource)
    internal var bookmarkTicket by mutableStateOf<BookmarkTicket?>(null)
        private set

    internal fun acceptsBookmark(ticket: BookmarkTicket): Boolean =
        bookmarkTicket == ticket && queueRevision.isCurrent(ticket.revision) &&
            error == null && !buffering && lengthMs > 0 && player?.isSeekable == true
    private val main = Handler(Looper.getMainLooper())
    private val queueRevision = PlaybackRevision()
    private var resolveJob: kotlinx.coroutines.Job? = null
    private var libVlc: LibVLC? = null
    private var player: MediaPlayer? = null
    /** Keeps the content:// descriptor libVLC is reading from open until the next item. */
    private var fdHolder: Closeable? = null
    /** Per item: whether a video output ever appeared, whether libVLC errored, and
     *  how far the clock got. Together they tell a damaged file (Playing, then
     *  EndReached at 0 with no Vout) from a normal end. Reset in [playIndex]. */
    private var sawVout = false
    private var encounteredError = false
    private var maxTimeMs = 0L
    private var loopback: LoopbackStream? = null
    private var views: Pair<SurfaceView, SurfaceView>? = null
    private var layoutListener: IVLCVout.OnNewVideoLayoutListener? = null

    var items by mutableStateOf<List<PlayItem>>(emptyList()); private set
    var index by mutableIntStateOf(0); private set
    var playing by mutableStateOf(false); private set
    var buffering by mutableStateOf(false); private set
    /** True while the first play waits for the font cache build (fresh install). */
    var preparingFonts by mutableStateOf(false); private set
    var timeMs by mutableLongStateOf(0L); private set
    var lengthMs by mutableLongStateOf(0L); private set
    var ended by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var retryAllowed by mutableStateOf(false); private set
    var layout by mutableStateOf<VideoLayout?>(null); private set
    var rate by mutableStateOf(1f); private set
    var audioDelayMs by mutableLongStateOf(0L); private set
    var subDelayMs by mutableLongStateOf(0L); private set
    var hwDecoding by mutableStateOf(prefs.hardwareDecoding); private set
    /** Bumps whenever track lists change, so the UI re-reads them. */
    var tracksVersion by mutableIntStateOf(0); private set
    var codecInfo by mutableStateOf(""); private set
    /** v0.15: "HW" or "SW", the decoder actually in use (see [DecoderInfo]). */
    var decoderLabel by mutableStateOf(""); private set
    /** v0.15: press-and-hold 2× is active; [rate] keeps the user's own speed. */
    var holding by mutableStateOf(false); private set
    val ab = AbRepeat()
    var abVersion by mutableIntStateOf(0); private set

    val current: PlayItem? get() = items.getOrNull(index)
    val hasNext get() = index < items.size - 1
    val hasPrev get() = index > 0

    var onStateChanged: (() -> Unit)? = null

    private fun options(): ArrayList<String> = arrayListOf(
        "--audio-time-stretch",
        "--sub-text-scale=${prefs.subtitleScale}",
        "--freetype-color=${prefs.subtitleColor}",
        "--freetype-outline-thickness=${if (prefs.subtitleBackground) 0 else 4}",
        "--freetype-background-opacity=${if (prefs.subtitleBackground) 160 else 0}",
        "--freetype-background-color=0",
        "--sub-autodetect-fuzzy=3",
    ).apply {
        if (app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) add("-vv")
    }

    private fun ensure(): MediaPlayer {
        player?.let { return it }
        android.util.Log.d("SbPlayer", "new libVLC player")
        val lib = LibVLC(app, options()).also { libVlc = it }
        return MediaPlayer(lib).also { mp ->
            mp.setEventListener { event -> if (player === mp) onEvent(event) }
            player = mp
            views?.let { (v, s) -> attachTo(mp, v, s) }
        }
    }

    private fun onEvent(e: MediaPlayer.Event) {
        if (e.type != MediaPlayer.Event.TimeChanged && e.type != MediaPlayer.Event.PositionChanged) android.util.Log.d("SbPlayer", "raw event 0x${Integer.toHexString(e.type)} player=${player != null}")
        val mp = player ?: return
        if (e.type != MediaPlayer.Event.TimeChanged && e.type != MediaPlayer.Event.PositionChanged && e.type != MediaPlayer.Event.Buffering)
            android.util.Log.d("SbPlayer", "event 0x${Integer.toHexString(e.type)}")
        when (e.type) {
            MediaPlayer.Event.Playing -> {
                playing = true; buffering = false; ended = false; error = null
                onStateChanged?.invoke()
                if (autoSubPending) {
                    autoSubPending = false
                    if (mp.spuTrack == -1) mp.spuTracks?.firstOrNull { it.id != -1 }?.let { mp.spuTrack = it.id; tracksVersion++ }
                }
            }
            MediaPlayer.Event.Paused -> { playing = false; onStateChanged?.invoke() }
            MediaPlayer.Event.Stopped -> { playing = false; onStateChanged?.invoke() }
            MediaPlayer.Event.Buffering -> buffering = e.buffering < 100f
            MediaPlayer.Event.TimeChanged -> {
                timeMs = e.timeChanged
                if (timeMs > maxTimeMs) maxTimeMs = timeMs
                ab.check(timeMs)?.let { mp.setTime(it) }
            }
            MediaPlayer.Event.LengthChanged -> lengthMs = e.lengthChanged
            MediaPlayer.Event.Vout -> sawVout = true
            MediaPlayer.Event.ESAdded, MediaPlayer.Event.ESDeleted, MediaPlayer.Event.ESSelected -> { tracksVersion++; readCodec() }
            MediaPlayer.Event.EndReached -> {
                playing = false; buffering = false
                saveResume(0)
                when {
                    // A damaged file can report Playing and still end at 0 with no
                    // Vout and no clock updates (moov atom not found), without
                    // EncounteredError; surface the error text instead of silently
                    // looking finished (or skipping to the next item).
                    PlayerMath.endedAtZero(maxTimeMs, sawVout, encounteredError) -> {
                        error = app.getString(R.string.player_error_cant_play)
                        ended = false; onStateChanged?.invoke()
                    }
                    hasNext -> playIndex(index + 1)
                    else -> { ended = true; onStateChanged?.invoke() }
                }
            }
            MediaPlayer.Event.EncounteredError -> {
                playing = false; buffering = false; ended = false
                encounteredError = true
                error = app.getString(R.string.player_error_cant_play)
                onStateChanged?.invoke()
            }
        }
    }

    private fun readCodec() {
        val v = runCatching { player?.currentVideoTrack }.getOrNull()
        codecInfo = v?.let { "${it.codec ?: "video"} ${it.width}×${it.height}" } ?: ""
        decoderLabel = if (v == null) "" else {
            val mime = DecoderInfo.mimeFor(DecoderInfo.fourccText(v.fourcc), v.codec)
            DecoderInfo.label(hwDecoding, mime) { m -> hasHardwareDecoder(m, v.width, v.height) }
        }
    }

    private fun hasHardwareDecoder(mime: String, w: Int, h: Int): Boolean = runCatching {
        android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
            !info.isEncoder && info.isHardwareAccelerated && !info.isSoftwareOnly &&
                info.supportedTypes.any { it.equals(mime, ignoreCase = true) } &&
                (w <= 0 || h <= 0 || runCatching {
                    info.getCapabilitiesForType(mime).videoCapabilities?.isSizeSupported(w, h) ?: true
                }.getOrDefault(true))
        }
    }.getOrDefault(false)

    // ---- Views ----

    fun attachViews(video: SurfaceView, subs: SurfaceView, onLayout: (VideoLayout) -> Unit) {
        layoutListener = IVLCVout.OnNewVideoLayoutListener { _, w, h, vw, vh, sn, sd ->
            sawVout = true
            val l = VideoLayout(w, h, vw, vh, sn, sd); layout = l; onLayout(l)
            android.util.Log.d("SbPlayer", "layout $l")
        }
        views = video to subs
        attachTo(ensure(), video, subs)
        deferredOpen?.invoke()
    }

    /** (player, view) currently attached: libVLC's AWindow throws if views are re-attached needlessly. */
    private var attached: Pair<MediaPlayer, SurfaceView>? = null

    private fun attachTo(mp: MediaPlayer, video: SurfaceView, subs: SurfaceView) {
        val vout = mp.vlcVout
        if (attached?.first === mp && attached?.second === video && vout.areViewsAttached()) {
            setWindowSize(video.width.takeIf { it > 0 } ?: video.resources.displayMetrics.widthPixels,
                video.height.takeIf { it > 0 } ?: video.resources.displayMetrics.heightPixels)
            return
        }
        android.util.Log.d("SbPlayer", "attach views (wasAttached=${vout.areViewsAttached()})")
        if (vout.areViewsAttached()) vout.detachViews()
        attached = mp to video
        vout.setVideoView(video)
        vout.setSubtitlesView(subs)
        vout.attachViews(layoutListener)
        setWindowSize(video.width.takeIf { it > 0 } ?: video.resources.displayMetrics.widthPixels,
            video.height.takeIf { it > 0 } ?: video.resources.displayMetrics.heightPixels)
    }

    fun setWindowSize(w: Int, h: Int) { player?.vlcVout?.setWindowSize(w, h) }

    /** Audio-only while in the background (no surface to draw on). */
    private var videoOff = false
    fun setVideoEnabled(on: Boolean) {
        if (on == !videoOff) return
        videoOff = !on
        runCatching { player?.setVideoTrackEnabled(on) }
    }

    fun detachViews() {
        android.util.Log.d("SbPlayer", "detach views")
        views = null
        attached = null
        player?.vlcVout?.let { if (it.areViewsAttached()) it.detachViews() }
    }

    // ---- Queue ----

    fun setQueue(list: List<PlayItem>, start: Int) {
        clearRequest()
        items = list
        playIndex(start)
    }

    /** An invalid new request must neither show nor continue a previous video. */
    fun clearRequest() {
        saveResume()
        queueRevision.advance()
        bookmarkTicket = null
        resolveJob?.cancel()
        resolveJob = null
        deferredOpen = null
        releasePlayer()
        fdHolder?.let { runCatching { it.close() } }; fdHolder = null
        loopback?.let { runCatching { it.stop() } }; loopback = null
        items = emptyList()
        index = -1
        playing = false; buffering = false; ended = false; preparingFonts = false
        layout = null; error = null; retryAllowed = false; pendingResume = 0L
        holding = false; timeMs = 0; lengthMs = 0
        codecInfo = ""; decoderLabel = ""
        onStateChanged?.invoke()
    }

    fun playIndex(i: Int, startOverride: Long? = null) {
        if (i !in items.indices) return
        if (i != index) saveResume()
        index = i
        ab.clear(); abVersion++
        val item = items[i]
        val load = queueRevision.advance()
        bookmarkTicket = null
        resolveJob?.cancel()
        deferredOpen = null
        ended = false; error = null; retryAllowed = true; timeMs = 0; lengthMs = 0; layout = null; buffering = true
        preparingFonts = false
        sawVout = false; encounteredError = false; maxTimeMs = 0
        resolveJob = container.appScope.launch {
            // A video opened while the font cache is still building would make
            // libVLC scan the fonts a second time on its input thread; wait for
            // the background build instead (bounded, then play regardless).
            pendingFontWarmup()?.takeIf { !it.isCompleted }?.let { warmup ->
                withContext(Dispatchers.Main) { if (queueRevision.isCurrent(load)) preparingFonts = true }
                withTimeoutOrNull(60_000) { warmup.await() }
                withContext(Dispatchers.Main) { if (queueRevision.isCurrent(load)) preparingFonts = false }
            }
            val resume = startOverride ?: resumeFor(item)
            val target = try {
                resolve(item)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            // Remote/cache copies never become bookmark sources just because VLC reads local bytes.
            val bookmarkSource = if (target != null && !item.viaLoopback &&
                FullPlayer.isVideoName(item.name) && isLocalBookmarkReference(item.uri)
            ) withContext(Dispatchers.IO) { BookmarkSource.capture(app, target) } else null
            withContext(Dispatchers.Main) {
                if (!queueRevision.isCurrent(load) || items.getOrNull(index) != item) return@withContext
                if (target == null) {
                    buffering = false
                    error = app.getString(R.string.player_error_couldnt_open)
                } else {
                    open(target, resume, exact = startOverride != null)
                    bookmarkTicket = bookmarkSource?.let { BookmarkTicket(load, it) }
                    if (item.mediaId >= 0) container.appScope.launch { container.library.markWatched(item.mediaId) }
                }
            }
        }
    }

    /** The user denied the media permission a raw file path needs: say so in the UI. */
    fun showNoAccess() {
        buffering = false; playing = false; ended = false; retryAllowed = false
        error = app.getString(R.string.player_error_no_access)
        onStateChanged?.invoke()
    }

    fun retry() { if (retryAllowed && current != null && error != null) playIndex(index) }

    fun next() { if (hasNext) playIndex(index + 1) }
    fun prev() { if (timeMs > 5_000 || !hasPrev) seekTo(0) else playIndex(index - 1) }

    private fun resumeFor(item: PlayItem): Long =
        if (item.mediaId >= 0) 0L else prefs.resumeFor(item.uri)

    /** The URI libVLC should open: library items go through their source (offline copy first); remote bytes via the loopback. */
    private suspend fun resolve(item: PlayItem): String {
        var uri = item.uri
        if (item.mediaId >= 0) container.db.media().byId(item.mediaId)?.let { m -> uri = container.library.playback(m).uri.toString() }
        val needsLoopback = uri.startsWith(RemotePaths.SCHEME + "://") || container.auth.isRemote(uri)
        if (!needsLoopback) return uri
        val lb = loopback ?: LoopbackStream(container.playback.dataSourceFactory).also { loopback = it }
        return withContext(Dispatchers.IO) { lb.register(uri) }
    }

    private var pendingResume = 0L
    private var autoSubPending = false

    /** Opening before the surfaces exist makes libVLC skip MediaCodec, so wait for the views. */
    private var deferredOpen: (() -> Unit)? = null

    private fun open(uri: String, resumeMs: Long, exact: Boolean = false) {
        if (views == null && !videoOff) { deferredOpen = { open(uri, resumeMs, exact) }; return }
        deferredOpen = null
        val mp = runCatching { ensure() }.getOrNull()
        if (mp == null) {
            buffering = false
            error = app.getString(R.string.player_error_couldnt_open)
            return
        }
        val lib = libVlc ?: return
        fdHolder?.let { runCatching { it.close() } }; fdHolder = null
        val u = Uri.parse(uri)
        val media = try {
            when (u.scheme) {
                "content" -> {
                    // Hand libVLC the plain file descriptor (its fd access module seeks
                    // and sizes regular files itself), like the VLC app does. The
                    // AssetFileDescriptor constructor is callback media meant for APK
                    // assets: content providers report an unknown length for it and
                    // its dup()ed reads share one file offset, which stalls external
                    // content:// files after the demuxer probe. Keep the descriptor
                    // open for as long as libVLC reads from it.
                    val pfd = app.contentResolver.openFileDescriptor(u, "r")
                    if (pfd != null) {
                        fdHolder = pfd
                        Media(lib, pfd.fileDescriptor)
                    } else {
                        val afd = app.contentResolver.openAssetFileDescriptor(u, "r")
                            ?: error("no fd")
                        fdHolder = afd
                        Media(lib, afd)
                    }
                }
                // file:// and bare paths (the Files app passes raw paths). Since the
                // suite split this app no longer inherits Scrollback's storage
                // access, so an unreadable path is a permission problem, not a
                // damaged file: say so instead of letting libVLC fail silently.
                "file", null -> {
                    val path = u.path ?: uri
                    val file = File(path)
                    if (file.exists() && !file.canRead()) {
                        showNoAccess()
                        return
                    }
                    Media(lib, path)
                }
                else -> Media(lib, u)
            }
        } catch (e: Exception) {
            if (e is SecurityException) showNoAccess() else {
                buffering = false
                error = app.getString(R.string.player_error_couldnt_open)
            }
            return
        }
        media.setHWDecoderEnabled(hwDecoding, false)
        pendingResume = if (exact && resumeMs > 0 || PlayerMath.shouldResume(resumeMs, 0)) resumeMs else 0
        if (pendingResume > maxTimeMs) maxTimeMs = pendingResume
        if (pendingResume > 0) media.addOption(":start-time=${pendingResume / 1000.0}")
        mp.media = media
        media.release()
        autoSubPending = prefs.autoSubtitles
        holding = false; decoderLabel = ""
        mp.rate = rate
        mp.play()
        // Delays are per media in libVLC; re-apply the user's choice.
        mp.audioDelay = audioDelayMs * 1000
        mp.spuDelay = subDelayMs * 1000
    }

    /** Last resume point that was applied when the file opened (for the "Resumed at" toast). */
    val resumedAt: Long get() = pendingResume

    // ---- Controls ----

    fun toggle() {
        val mp = player ?: return
        // Go by the reported state, not mp.isPlaying: while an item is stuck opening
        // libVLC can consider itself playing before Playing ever fires, so the Play
        // button the user sees would pause instead of play.
        if (ended) playIndex(index, 0) else if (playing) mp.pause() else mp.play()
    }
    fun pause() { player?.takeIf { it.isPlaying }?.pause() }
    fun play() { player?.play() }
    fun seekTo(ms: Long) {
        val mp = player ?: return
        val t = if (lengthMs > 0) ms.coerceIn(0, lengthMs) else ms.coerceAtLeast(0)
        mp.setTime(t); timeMs = t
    }
    fun setSpeed(s: Float) { rate = PlayerMath.clampSpeed(s); if (!holding) player?.rate = rate }

    /** v0.15: press and hold = 2× until released, then back to [rate]. */
    fun hold(on: Boolean) {
        if (on == holding) return
        holding = on
        player?.rate = if (on) HOLD_SPEED else rate
    }
    fun setAudioDelay(ms: Long) { audioDelayMs = ms; player?.audioDelay = ms * 1000 }
    fun setSubDelay(ms: Long) { subDelayMs = ms; player?.spuDelay = ms * 1000 }
    fun tapAb() { ab.tap(timeMs); abVersion++ }

    fun audioTracks(): List<Pair<Int, String>> = player?.audioTracks?.map { it.id to it.name }.orEmpty()
    fun audioTrack(): Int = player?.audioTrack ?: -1
    fun selectAudio(id: Int) { player?.setAudioTrack(id) }
    fun subTracks(): List<Pair<Int, String>> = player?.spuTracks?.map { it.id to it.name }.orEmpty()
    fun subTrack(): Int = player?.spuTrack ?: -1
    fun selectSub(id: Int) { player?.setSpuTrack(id) }

    /** Adds an external subtitle file (copied to the cache first, since libVLC reads paths). */
    suspend fun addSubtitle(uri: Uri, name: String): Boolean {
        val f = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(app.cacheDir, "subs").apply { mkdirs() }
                val safe = name.replace(Regex("[^A-Za-z0-9._ -]"), "_").ifBlank { "subtitle.srt" }
                val out = File(dir, safe)
                (app.contentResolver.openInputStream(uri) ?: error("Can't read the subtitle file")).use { inp -> out.outputStream().use { inp.copyTo(it) } }
                out
            }.getOrNull()
        } ?: return false
        return player?.addSlave(IMedia.Slave.Type.Subtitle, Uri.fromFile(f), true) ?: false
    }

    fun setHardwareDecoding(on: Boolean) {
        hwDecoding = on; prefs.hardwareDecoding = on
        playIndex(index, timeMs)
    }

    /** Subtitle styling lives in libVLC's options, so apply it by rebuilding the engine at the same spot. */
    fun rebuildForStyle() {
        val at = timeMs
        releasePlayer()
        playIndex(index, at)
    }

    // ---- Resume ----

    fun saveResume(force: Long? = null) {
        val item = current ?: return
        if (item.mediaId >= 0) return
        val pos = force ?: PlayerMath.positionToSave(timeMs, lengthMs)
        if (force == null && timeMs <= 0) return
        prefs.saveResume(item.uri, pos)
    }

    private fun releasePlayer() {
        player?.let { mp ->
            runCatching { mp.setEventListener(null); mp.vlcVout.detachViews(); mp.stop(); mp.release() }
        }
        player = null
        attached = null
        libVlc?.let { runCatching { it.release() } }
        libVlc = null
    }

    /** Stops everything (activity closed without background audio, or Stop in the notification). */
    fun release() = clearRequest()
}
