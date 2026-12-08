// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import app.nagisumi.core.media.data.prefs.FeedStateStore
import androidx.lifecycle.viewModelScope
import app.nagisumi.feed.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class FeedModel(private val container: AppContainer) : ViewModel() {
    val library = container.library
    val feedState = container.feedState
    val trash = container.trash
    val preferences = container.settings

    private val _tab = MutableStateFlow<FeedStateStore.Tab?>(null)
    val tab = _tab.asStateFlow()

    init {
        update { _tab.value = feedState.tab() }
    }
    val settings = container.settings.settings
    val sources = library.observeSources()
    val scanState = library.scanState

    private val operationFailed = MutableStateFlow(false)
    val failed = operationFailed.asStateFlow()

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
