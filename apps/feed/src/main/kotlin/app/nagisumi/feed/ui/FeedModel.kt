// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.nagisumi.core.media.data.db.MediaEntity
import app.nagisumi.core.media.data.db.isVideo
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import app.nagisumi.core.media.data.prefs.FeedStateStore
import androidx.lifecycle.viewModelScope
import app.nagisumi.core.servers.accounts.SharedAccountsClient
import app.nagisumi.feed.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val Context.watchLaterPreferences by preferencesDataStore(name = "watch_later")
private val savedClips = stringSetPreferencesKey("saved_clip_ids")
private val folderUnwatched = booleanPreferencesKey("unwatched_folders")
private val playlistUnwatched = booleanPreferencesKey("unwatched_playlists")

internal data class WatchLaterChange(val id: Long, val saved: Boolean)

internal data class FeedSession(
    val appUnlocked: Boolean = false,
    val hiddenRevealed: Boolean = false,
)

internal class FeedModel(private val container: AppContainer) : ViewModel() {
    val library = container.library
    val feedState = container.feedState
    val trash = container.trash
    val duplicates = container.duplicates
    val preferences = container.settings

    private val watchLater = container.watchLater
    val savedIds = watchLater.data.map { prefs ->
        prefs[savedClips].orEmpty().mapNotNull(String::toLongOrNull).toSet()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val folderFilter = watchLater.data.map { it[folderUnwatched] ?: false }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val playlistFilter = watchLater.data.map { it[playlistUnwatched] ?: false }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val changes = MutableStateFlow<WatchLaterChange?>(null)
    val watchLaterChange = changes.asStateFlow()

    fun setUnwatched(playlist: Boolean, value: Boolean) = update {
        watchLater.edit { it[if (playlist) playlistUnwatched else folderUnwatched] = value }
    }

    fun toggleWatchLater(item: MediaEntity) = update {
        if (item.id <= 0 || item.missing || !item.isVideo) return@update
        val session = _session.value
        val guard = privacy.value ?: return@update
        if (guard.requirePinOnLaunch && guard.hasPin && !session.appUnlocked) return@update
        if (item.hidden && guard.hasPin && !session.hiddenRevealed) return@update
        val key = item.id.toString()
        val result = watchLater.edit { prefs ->
            val previous = prefs[savedClips].orEmpty()
            prefs[savedClips] = if (key in previous) previous - key else previous + key
        }
        changes.value = WatchLaterChange(item.id, key in result[savedClips].orEmpty())
    }

    fun finishWatchLaterChange(change: WatchLaterChange, undo: Boolean) = update {
        if (!changes.compareAndSet(change, null) || !undo) return@update
        val key = change.id.toString()
        watchLater.edit { prefs ->
            val ids = prefs[savedClips].orEmpty()
            if ((key in ids) == change.saved) {
                prefs[savedClips] = if (change.saved) ids - key else ids + key
            }
        }
    }

    fun items(spec: FeedSpec, showHidden: Boolean) = if (spec == FeedSpec.WatchLater) {
        library.videos(showHidden).combine(savedIds) { clips, ids -> clips.filter { it.id in ids } }
    } else spec.items(library, showHidden)

    private val _tab = MutableStateFlow<FeedStateStore.Tab?>(null)
    val tab = _tab.asStateFlow()

    private val _session = MutableStateFlow(FeedSession())
    val session = _session.asStateFlow()
    private var stoppedAt: Long? = null

    val settings = container.settings.settings
    val privacy = settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val sources = library.observeSources()
    val scanState = library.scanState

    private val operationFailed = MutableStateFlow(false)
    val failed = operationFailed.asStateFlow()

    init {
        update { _tab.value = feedState.tab() }
    }

    fun backgrounded() {
        stoppedAt = SystemClock.elapsedRealtime()
    }

    fun foregrounded() {
        val stop = stoppedAt
        stoppedAt = null
        if (stop != null && SystemClock.elapsedRealtime() - stop > 30_000) {
            _session.value = FeedSession()
        }
    }

    suspend fun verifyPin(pin: String): Boolean = try {
        withContext(Dispatchers.Default) { preferences.verifyPin(pin) }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        false
    }

    suspend fun setPin(pin: String) {
        withContext(Dispatchers.Default) { preferences.setPin(pin) }
        _session.value = FeedSession(appUnlocked = true)
    }

    fun removePin() = update {
        preferences.clearPin()
        _session.value = FeedSession()
    }

    fun unlock() {
        _session.value = _session.value.copy(appUnlocked = true)
    }

    fun revealHidden(reveal: Boolean) {
        _session.value = _session.value.copy(hiddenRevealed = reveal)
    }

    fun setMode(mode: Int) = update {
        val current = _tab.value ?: return@update
        _tab.value = current.copy(mode = mode)
        feedState.setMode(mode)
    }

    fun reshuffle() = update {
        val current = _tab.value ?: return@update
        val seed = kotlin.random.Random.nextLong()
        _tab.value = current.copy(seed = seed)
        feedState.setSeed(seed)
    }

    fun addFolder(uri: Uri, internalStorage: String) = update {
        val id = DocumentsContract.getTreeDocumentId(uri)
        val path = id.substringAfter(':')
        val label = path.substringAfterLast('/').ifBlank {
            if (id.startsWith("primary:")) internalStorage else id
        }
        library.addLocalFolder(uri, label)
    }

    fun removeFolder(id: Long) = update { library.removeSource(id) }

    /** Imports servers shared by the launcher (task 070); reports the count. */
    fun importSharedAccounts(context: Context, onDone: (Int?) -> Unit) {
        viewModelScope.launch {
            val count = runCatching {
                SharedAccountsClient.importInto(context, container.accounts)
            }.getOrNull()
            onDone(count)
        }
    }

    fun clearError() {
        operationFailed.value = false
    }

    fun update(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                operationFailed.value = true
            }
        }
    }
}
