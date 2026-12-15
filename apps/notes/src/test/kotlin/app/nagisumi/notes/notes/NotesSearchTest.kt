// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.notes

import app.nagisumi.core.files.FileNode
import app.nagisumi.core.files.NodeKind
import app.nagisumi.notes.ui.NoteListAnchor
import app.nagisumi.notes.ui.NotesSearchIndex
import app.nagisumi.notes.ui.noteAnchorIndex
import org.junit.Assert.assertEquals
import org.junit.Test

class NotesSearchTest {
    @Test fun findsGeneratedNotesByNameAndFolderWithoutDroppingLargeLists() {
        val entries = (0 until 2000).map { i ->
            FileNode(NodeKind.RAW, "/fixture/$i.md", "Generated $i.md", isDir = false) to
                if (i < 300) "Ink shelf" else "Paper shelf"
        }
        val index = NotesSearchIndex(entries)
        assertEquals(2000, index.find(" ").size)
        assertEquals(300, index.find("INK shelf").size)
        assertEquals("Generated 1999.md", index.find(" generated 1999 ").single().first.name)
        assertEquals(emptyList<Pair<FileNode, String>>(), index.find("Missing note"))
    }

    @Test fun reopeningPreservesTheNoteKeyWhenAnotherNoteMovesEarlier() {
        val anchor = NoteListAnchor("b", index = 5, offset = 30, query = "generated", rootKey = "root")
        assertEquals(6, noteAnchorIndex(listOf("new", "a", "b", "c"), anchor, 4))
        assertEquals(5, noteAnchorIndex(listOf("new", "a", "c"), anchor, 4))
        assertEquals(3, noteAnchorIndex(emptyList(), anchor, 4))
    }
}
