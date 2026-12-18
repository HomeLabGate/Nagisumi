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
import app.nagisumi.notes.notes.NoteSave
import app.nagisumi.notes.notes.VaultIndex
import app.nagisumi.notes.notes.VaultNote
import app.nagisumi.notes.notes.noteSaveDecision
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class NoteEditorViewModel(
    private val repository: NotesRepository,
    private val appScope: CoroutineScope,
    private val uri: Uri,
    private val write: (suspend (FileNode, String) -> Boolean)? = null,
) : ViewModel() {
    private val saveMutex = Mutex()
    private var autosaveJob: Job? = null
    private var linksJob: Job? = null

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
    var saveFailed by mutableStateOf(false)
        private set
    var conflict by mutableStateOf(false)
        private set
    internal var vault by mutableStateOf<VaultIndex?>(null)
        private set
    internal var backlinks by mutableStateOf<List<VaultNote>>(emptyList())
        private set
    var indexing by mutableStateOf(false)
        private set

    internal fun refreshLinks(force: Boolean = false) {
        if (!markdown) return
        linksJob?.cancel()
        linksJob = viewModelScope.launch {
            indexing = true
            try {
                updateVault(repository.vaultIndex(force))
            } finally {
                indexing = false
            }
        }
    }

    private suspend fun updateVault(index: VaultIndex) {
        val source = uri.toString()
        vault = index
        backlinks = withContext(Dispatchers.Default) { index.backlinks(source) }
    }

    internal suspend fun link(target: String): List<VaultNote> {
        var index = vault ?: repository.vaultIndex()
        var result = index.resolve(uri.toString(), target)
        if (result.isEmpty()) {
            index = repository.vaultIndex(force = true)
            result = index.resolve(uri.toString(), target)
        }
        updateVault(index)
        return result
    }

    internal suspend fun findTaggedNotes(tag: String): List<VaultNote> {
        // Check the current granted vault, not a snapshot retained from an earlier preview.
        val index = repository.vaultIndex()
        return withContext(Dispatchers.Default) {
            index.notesWithTag(uri.toString(), tag).sortedBy { it.path.lowercase() }
        }
    }

    suspend fun saveDraftCopy(): Uri? = saveMutex.withLock {
        val original = file ?: return@withLock null
        if (!conflict || !dirty) return@withLock null
        val draft = value.text
        saving = true
        try {
            withContext(NonCancellable) {
                val copy = repository.saveDraftCopy(original, draft)
                if (copy == null) {
                    saveFailed = true
                    _saveFailures.tryEmit(Unit)
                    return@withContext null
                }
                if (value.text != draft) return@withContext null
                val external = repository.readText(original) ?: saved
                saved = external
                value = TextFieldValue(external)
                conflict = false
                saveFailed = false
                copy.uri
            }
        } finally {
            saving = false
        }
    }

    private suspend fun checkedWrite(target: FileNode, expected: String, draft: String): NoteSave {
        val customWrite = write ?: return repository.writeIfUnchanged(target, expected, draft)
        val check = noteSaveDecision(expected, repository.readText(target))
        if (check != NoteSave.SAVED) return check
        return if (customWrite(target, draft)) NoteSave.SAVED else NoteSave.FAILED
    }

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
        val changed = newValue.text != value.text
        value = newValue
        if (!changed) return
        autosaveJob?.cancel()
        // Undo can return to the old saved text while a different write is in flight.
        if (dirty || saving) {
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
    suspend fun save(): Boolean = saveMutex.withLock {
        if (!dirty) return@withLock true
        val target = file ?: return@withLock false
        val text = value.text
        saving = true
        try {
            // Cancelling the debounce must not lose the result of a write already on disk.
            withContext(NonCancellable) {
                when (checkedWrite(target, saved, text)) {
                    NoteSave.SAVED -> {
                        saved = text
                        conflict = false
                        saveFailed = false
                        true
                    }
                    NoteSave.CONFLICT -> {
                        conflict = true
                        saveFailed = false
                        false
                    }
                    NoteSave.FAILED -> {
                        saveFailed = true
                        _saveFailures.tryEmit(Unit)
                        false
                    }
                }
            }
        } finally {
            saving = false
        }
    }

    fun discardChanges() {
        autosaveJob?.cancel()
        value = TextFieldValue(saved)
        conflict = false
        saveFailed = false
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
        if (target != null && wasLoaded && (dirty || saving)) {
            // Wait for any in-flight autosave before writing the final snapshot.
            appScope.launch {
                saveMutex.withLock {
                    if (latest != saved) checkedWrite(target, saved, latest)
                }
            }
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
