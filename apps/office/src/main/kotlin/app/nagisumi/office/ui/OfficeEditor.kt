// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.files.FileNode
import app.nagisumi.office.Csv
import app.nagisumi.office.OfficeFormat
import app.nagisumi.office.OfficeIo
import app.nagisumi.office.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface EditableDocument {
    data class Plain(val text: String) : EditableDocument
    data class Table(val rows: List<List<String>>, val delimiter: Char) : EditableDocument
}

private class OfficeEditorModel : ViewModel() {
    var document by mutableStateOf<EditableDocument?>(null)
        private set
    var failed by mutableStateOf(false)
        private set
    var dirty by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set

    fun load(office: OfficeIo, uri: Uri, node: FileNode, format: OfficeFormat) {
        if (document != null) return
        viewModelScope.launch {
            officeResult {
                withContext(Dispatchers.IO) {
                    val input = office.readText(node)
                    val loaded = if (format == OfficeFormat.TEXT) EditableDocument.Plain(input)
                    else {
                        val delimiter = if (format == OfficeFormat.TSV) '\t' else Csv.sniff(input)
                        val rows = Csv.rectangular(Csv.parse(input, delimiter))
                        EditableDocument.Table(rows.ifEmpty { listOf(listOf("")) }, delimiter)
                    }
                    office.remember(uri, node.name, format)
                    loaded
                }
            }.onSuccess { document = it }.onFailure { failed = true }
        }
    }

    fun update(document: EditableDocument) {
        if (saving || this.document == document) return
        this.document = document
        dirty = true
    }

    suspend fun save(office: OfficeIo, node: FileNode, copy: Uri? = null): Boolean {
        val snapshot = document ?: return false
        if (saving) return false
        saving = true
        try {
            val saved = withContext(Dispatchers.IO) {
                val text = when (snapshot) {
                    is EditableDocument.Plain -> snapshot.text
                    is EditableDocument.Table -> Csv.write(snapshot.rows, snapshot.delimiter)
                }
                if (copy != null) office.writeTo(copy, text)
                else node.canWrite && office.writeText(node, text)
            }
            if (saved) dirty = false
            return saved
        } finally {
            saving = false
        }
    }
}

@Composable
internal fun OfficeEditor(
    office: OfficeIo,
    uri: Uri,
    node: FileNode,
    format: OfficeFormat,
    onBack: () -> Unit,
    openElsewhere: @Composable () -> Unit,
) {
    val model: OfficeEditorModel = viewModel { OfficeEditorModel() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var leaveDialog by rememberSaveable { mutableStateOf(false) }
    var leaveAfterCopy by rememberSaveable { mutableStateOf(false) }
    val mime = when (format) {
        OfficeFormat.TSV -> "text/tab-separated-values"
        OfficeFormat.CSV -> "text/csv"
        else -> "text/plain"
    }
    LaunchedEffect(node.key) { model.load(office, uri, node, format) }
    val copy = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime)) {
        val leave = leaveAfterCopy
        leaveAfterCopy = false
        if (it != null) scope.launch {
            if (model.save(office, node, it)) {
                Toast.makeText(context, R.string.office_saved_copy, Toast.LENGTH_SHORT).show()
                if (leave) onBack()
            } else Toast.makeText(context, R.string.office_save_error, Toast.LENGTH_LONG).show()
        }
    }
    fun save(leave: Boolean = false) {
        scope.launch {
            if (model.saving) return@launch
            if (model.save(office, node)) {
                Toast.makeText(context, R.string.office_saved, Toast.LENGTH_SHORT).show()
                if (leave) onBack()
            } else {
                leaveAfterCopy = leave
                copy.launch(node.name)
            }
        }
    }
    val back = {
        if (!model.saving) {
            if (model.dirty) leaveDialog = true else onBack()
        }
    }
    BackHandler(enabled = model.dirty || model.saving, onBack = back)
    var menu by rememberSaveable { mutableStateOf(false) }
    val title = if (model.dirty) stringResource(R.string.office_unsaved_title, node.name)
    else node.name
    val document = model.document
    OfficeViewer(title, back, actions = {
        IconButton(onClick = { save() }, enabled = model.dirty && !model.saving) {
            Icon(Icons.Outlined.Save, stringResource(R.string.office_save))
        }
        Box {
            IconButton(
                onClick = { menu = true },
                enabled = document != null && !model.saving,
            ) {
                Icon(Icons.Outlined.Add, stringResource(R.string.office_edit_options))
            }
            DropdownMenu(
                menu,
                { menu = false },
                containerColor = NgColors.SurfaceHigh,
                shape = NgRadius.Card,
            ) {
                if (document is EditableDocument.Table) {
                    val columns = document.rows.first().size
                    EditorMenuItem(R.string.office_add_row) {
                        menu = false
                        val newRow = List(columns) { "" }
                        model.update(document.copy(rows = document.rows + listOf(newRow)))
                    }
                    EditorMenuItem(R.string.office_add_column) {
                        menu = false
                        model.update(document.copy(rows = document.rows.map { it + "" }))
                    }
                    EditorMenuItem(R.string.office_delete_column, enabled = columns > 1) {
                        menu = false
                        model.update(document.copy(rows = document.rows.map { it.dropLast(1) }))
                    }
                }
                EditorMenuItem(R.string.office_save_as) {
                    menu = false
                    copy.launch(node.name)
                }
            }
        }
        openElsewhere()
    }) {
        when (document) {
            is EditableDocument.Table -> CsvTableEditor(
                document,
                onChange = model::update,
            )
            is EditableDocument.Plain -> OutlinedTextField(
                value = document.text,
                onValueChange = { model.update(EditableDocument.Plain(it)) },
                modifier = Modifier.fillMaxSize().imePadding().padding(NgSpace.screenH),
                readOnly = model.saving,
            )
            null -> if (model.failed) ViewerMessage(stringResource(R.string.office_open_error))
            else ViewerLoading()
        }
    }
    if (leaveDialog) AlertDialog(
        onDismissRequest = { leaveDialog = false },
        title = { Text(stringResource(R.string.office_save_question)) },
        text = { Text(stringResource(R.string.office_unsaved_message, node.name)) },
        confirmButton = {
            TextButton(onClick = { leaveDialog = false; save(leave = true) }) {
                Text(stringResource(R.string.office_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { leaveDialog = false; onBack() }) {
                Text(stringResource(R.string.office_discard), color = NgColors.Danger)
            }
        },
    )
}

@Composable
private fun EditorMenuItem(label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
private fun CsvTableEditor(
    document: EditableDocument.Table,
    onChange: (EditableDocument.Table) -> Unit,
) {
    var editRow by rememberSaveable { mutableStateOf<Int?>(null) }
    var editColumn by rememberSaveable { mutableStateOf<Int?>(null) }
    var rowMenu by rememberSaveable { mutableStateOf<Int?>(null) }
    val rows = document.rows
    val columns = rows.first().size
    val separator = stringResource(
        when (document.delimiter) {
            '\t' -> R.string.office_tab
            ';' -> R.string.office_semicolon
            else -> R.string.office_comma
        },
    )
    ViewerMessage(stringResource(R.string.office_table_summary, rows.size, columns, separator))
    TableGrid(
        rows,
        columns,
        onCellClick = { row, column ->
            editRow = row
            editColumn = column
        },
        onRowLongClick = { rowMenu = it },
    )
    val row = editRow
    val column = editColumn
    val original = row?.let { rows.getOrNull(it) }?.let { column?.let(it::getOrNull) }
    if (row != null && column != null && original != null) {
        var text by rememberSaveable(row, column) { mutableStateOf(original) }
        val close = { editRow = null; editColumn = null }
        AlertDialog(
            onDismissRequest = close,
            title = {
                Text(stringResource(R.string.office_cell_name, columnName(column), row + 1))
            },
            text = {
                OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 6)
            },
            confirmButton = {
                TextButton(onClick = {
                    val changed = rows.toMutableList()
                    changed[row] = rows[row].toMutableList().apply { this[column] = text }
                    onChange(document.copy(rows = changed))
                    close()
                }) { Text(stringResource(R.string.office_done)) }
            },
            dismissButton = {
                TextButton(onClick = close) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
    rowMenu?.takeIf { it in rows.indices }?.let { index ->
        fun changeRows(edit: MutableList<List<String>>.() -> Unit) {
            rowMenu = null
            onChange(document.copy(rows = rows.toMutableList().apply(edit)))
        }
        AlertDialog(
            onDismissRequest = { rowMenu = null },
            title = { Text(stringResource(R.string.office_row_number, index + 1)) },
            text = {
                Column {
                    EditorMenuItem(R.string.office_insert_above) {
                        changeRows { add(index, List(columns) { "" }) }
                    }
                    EditorMenuItem(R.string.office_insert_below) {
                        changeRows { add(index + 1, List(columns) { "" }) }
                    }
                    EditorMenuItem(R.string.office_delete_row) {
                        changeRows {
                            removeAt(index)
                            if (isEmpty()) add(List(columns) { "" })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { rowMenu = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
