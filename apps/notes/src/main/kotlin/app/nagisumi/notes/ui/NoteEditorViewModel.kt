// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.ui

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nagisumi.core.files.FileNode
import app.nagisumi.notes.data.NotesRepository
import app.nagisumi.notes.notes.MdEdit
import app.nagisumi.notes.notes.NoteText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class NoteEditorViewModel(
    private val repository: NotesRepository,
    private val appScope: CoroutineScope,
    private val uri: Uri,
) : ViewModel() {
    private val saveMutex = Mutex()
    private var autosaveJob: Job? = null

    private val _saveFailures = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saveFailures: SharedFlow<Unit> = _saveFailures.asSharedFlow()

    var file by mutableStateOf<FileNode?>(null)
        private set
    var loaded by mutableStateOf<String?>(null)
        private set
    var failed by mutableStateOf(false)
        private set
    var value by mutableStateOf(TextFieldValue(""))
        private set
    private var saved by mutableStateOf("")
    var saving by mutableStateOf(false)
        private set
    var preview by mutableStateOf(false)
        private set
    var direction by mutableStateOf(AUTO)
        private set

    val dirty: Boolean get() = loaded != null && value.text != saved
    val markdown: Boolean get() = file?.name?.let(NoteText::isMarkdown) == true

    init {
        viewModelScope.launch {
            val resolved = repository.resolve(uri)
            file = resolved
            if (resolved == null) {
                failed = true
                return@launch
            }
            val text = repository.readText(resolved)
            if (text == null) {
                failed = true
            } else {
                loaded = text
                saved = text
                value = TextFieldValue(text)
                preview = markdown && text.isNotBlank()
            }
        }
        viewModelScope.launch {
            direction = repository.notesDirection()
        }
    }

    fun onValueChange(newValue: TextFieldValue) {
        value = newValue
        autosaveJob?.cancel()
        if (dirty) {
            autosaveJob = viewModelScope.launch {
                delay(AUTOSAVE_DELAY_MS)
                save()
            }
        }
    }

    fun apply(edit: MdEdit.Edit) {
        onValueChange(TextFieldValue(edit.text, TextRange(edit.start, edit.end)))
    }

    fun setPreviewMode(value: Boolean) {
        preview = value
    }

    /** Serialize saves so an older autosave cannot overwrite a newer manual save. */
    suspend fun save(): Boolean {
        if (!dirty) return true
        val target = file ?: return false
        saving = true
        return try {
            saveMutex.withLock {
                val text = value.text
                if (text == saved) return@withLock true
                val success = repository.writeText(target, text)
                if (success) {
                    saved = text
                } else {
                    _saveFailures.tryEmit(Unit)
                }
                success
            }
        } finally {
            saving = false
        }
    }

    fun cycleDirection(): String {
        val next = when (direction) {
            AUTO -> RTL
            RTL -> LTR
            else -> AUTO
        }
        direction = next
        viewModelScope.launch { repository.setNotesDirection(next) }
        return next
    }

    override fun onCleared() {
        val target = file
        val latest = value.text
        val wasLoaded = loaded != null
        val lastSaved = saved
        if (target != null && wasLoaded && latest != lastSaved) {
            // The destination is leaving composition, so its ViewModel scope is already closing.
            appScope.launch { repository.writeText(target, latest) }
        }
        super.onCleared()
    }

    companion object {
        const val AUTO = "auto"
        const val RTL = "rtl"
        const val LTR = "ltr"
        private const val AUTOSAVE_DELAY_MS = 1_200L
    }
}
