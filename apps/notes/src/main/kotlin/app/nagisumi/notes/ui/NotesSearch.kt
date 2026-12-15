// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.ui

import app.nagisumi.core.files.FileNode

/** Build and query on a worker dispatcher; the index covers names and parent folders only. */
internal class NotesSearchIndex(notes: List<Pair<FileNode, String>>) {
    private data class Entry(val row: Pair<FileNode, String>, val tokens: String)
    private val rows = notes.map { row -> Entry(row, (row.first.name + "\n" + row.second).lowercase()) }

    fun find(needle: String): List<Pair<FileNode, String>> {
        val query = needle.trim().lowercase()
        return if (query.isEmpty()) rows.map(Entry::row)
        else rows.filter { query in it.tokens }.map(Entry::row)
    }
}

internal data class NoteListAnchor(
    val noteKey: String?, val index: Int, val offset: Int, val query: String, val rootKey: String?,
)

internal fun noteAnchorIndex(keys: List<String>, anchor: NoteListAnchor, headerCount: Int): Int {
    val found = anchor.noteKey?.let(keys::indexOf) ?: -1
    return if (found >= 0) headerCount + found
    else anchor.index.coerceIn(0, (headerCount + keys.size - 1).coerceAtLeast(0))
}
