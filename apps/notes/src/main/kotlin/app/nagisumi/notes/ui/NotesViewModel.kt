// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nagisumi.core.files.FileNode
import app.nagisumi.notes.data.NotesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotesViewModel(
    private val repository: NotesRepository,
    askForFolder: Boolean,
) : ViewModel() {
    private val _root = MutableStateFlow<FileNode?>(null)
    val root: StateFlow<FileNode?> = _root.asStateFlow()

    private val _notes = MutableStateFlow<List<Pair<FileNode, String>>?>(null)
    val notes: StateFlow<List<Pair<FileNode, String>>?> = _notes.asStateFlow()

    private val _promptFolder = MutableStateFlow(false)
    val promptFolder: StateFlow<Boolean> = _promptFolder.asStateFlow()

    private var refreshJob: Job? = null
    internal var returnAnchor: NoteListAnchor? = null

    init {
        if (askForFolder) {
            viewModelScope.launch {
                _promptFolder.value = repository.consumeFolderPrompt()
            }
        }
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val current = repository.currentRoot()
            if (_root.value != null && _root.value?.key != current.key) {
                returnAnchor = null
                _notes.value = null
            }
            _root.value = current
            _notes.value = repository.listNotes(current)
        }
    }

    fun folderPickerLaunched() {
        _promptFolder.value = false
    }

    suspend fun selectFolder(uri: Uri): Boolean {
        val selected = repository.selectFolder(uri) ?: return false
        _root.value = selected
        returnAnchor = null
        _notes.value = null
        _notes.value = repository.listNotes(selected)
        return true
    }

    suspend fun createNote(title: String): FileNode? {
        val current = _root.value ?: repository.currentRoot().also { _root.value = it }
        return repository.createNote(current, title)
    }
}
