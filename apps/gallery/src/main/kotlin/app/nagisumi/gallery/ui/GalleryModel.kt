// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import android.net.Uri
import app.nagisumi.core.media.data.db.MediaEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nagisumi.gallery.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class GalleryModel(private val container: AppContainer) : ViewModel() {
    private val library = container.library
    val settings = container.settings.settings
    val sources = library.observeSources()
    val scanState = library.scanState

    private val operationFailed = MutableStateFlow(false)
    val failed = operationFailed.asStateFlow()

    fun images(newest: Boolean) = library.images(newest, showHidden = false)

    fun timeline(newest: Boolean) = library.gallery(newest, showHidden = false)

    private val selected = MutableStateFlow(TimelineSelection())
    val selection = selected.asStateFlow()

    fun toggleSelection(item: MediaEntity) = selected.update { it.toggle(item) }

    fun selectRange(items: List<MediaEntity>, end: MediaEntity) =
        selected.update { it.range(items, end) }

    fun clearSelection() { selected.value = TimelineSelection() }

    fun removeUnavailable(ids: Set<Long>) = selected.update { it.remove(ids) }

    suspend fun currentSelectionItems(): List<MediaEntity> = timeline(true).first()


    fun setNewestFirst(newest: Boolean) = update {
        container.settings.setPicturesNewestFirst(newest)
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

    private fun update(operation: suspend () -> Unit) {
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
