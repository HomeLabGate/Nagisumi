// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTest {
    @Test
    fun markdownBlocks() {
        val md = "---\ntags: [a]\n---\n# Title\n\nSome *text*\ncontinues.\n\n" +
            "- [x] done\n- [ ] todo\n  - nested\n1. first\n> quote\n\n" +
            "```kt\nval x = 1\n```\n| a | b |\n|---|---|\n| 1 | 2 |\n\n***"
        val blocks = Markdown.parse(md)
        assertEquals(MdBlock.FrontMatter("tags: [a]"), blocks[0])
        assertEquals(MdBlock.Heading(1, "Title"), blocks[1])
        assertEquals(MdBlock.Paragraph("Some *text* continues."), blocks[2])
        assertEquals(MdBlock.ListItem("done", 0, null, true), blocks[3])
        assertEquals(MdBlock.ListItem("todo", 0, null, false), blocks[4])
        assertEquals(MdBlock.ListItem("nested", 1, null, null), blocks[5])
        assertEquals(MdBlock.ListItem("first", 0, 1, null), blocks[6])
        assertEquals(MdBlock.Quote("quote"), blocks[7])
        assertEquals(MdBlock.Code("kt", "val x = 1"), blocks[8])
        assertEquals(
            MdBlock.Table(listOf("a", "b"), listOf(listOf("1", "2"))),
            blocks[9],
        )
        assertEquals(MdBlock.Rule, blocks[10])
    }

    @Test
    fun markdownInline() {
        val spans = Markdown.inline(
            "a **b** *c* `d` [e](http://x) [[Note|alias]] #tag snake_case ~~s~~",
        )
        assertTrue(spans.any { it.text == "b" && it.bold })
        assertTrue(spans.any { it.text == "c" && it.italic })
        assertTrue(spans.any { it.text == "d" && it.code })
        assertTrue(spans.any { it.text == "e" && it.link == "http://x" })
        assertTrue(spans.any { it.text == "alias" && it.wiki && it.link == "Note" })
        assertTrue(spans.any { it.text == "#tag" && it.tag })
        assertTrue(spans.any { "snake_case" in it.text && !it.italic })
        assertTrue(spans.any { it.text == "s" && it.strike })
    }

    @Test
    fun underscoreItalics() {
        val spans = Markdown.inline("with _Markdown_. and a_b_c")
        assertTrue(spans.any { it.text == "Markdown" && it.italic })
        assertTrue(spans.none { "_" in it.text && it.italic })
        assertTrue(spans.any { "a_b_c" in it.text && !it.italic })
    }

    @Test
    fun toolbarEdits() {
        assertEquals(MdEdit.Edit("a **bc** d", 4, 6), MdEdit.wrap("a bc d", 2, 4, "**"))
        assertEquals(MdEdit.Edit("a bc d", 2, 4), MdEdit.wrap("a **bc** d", 2, 8, "**"))
        assertEquals("- one\n- two", MdEdit.prefixLines("one\ntwo", 0, 7, "- ").text)
        assertEquals("one\ntwo", MdEdit.prefixLines("- one\n- two", 0, 11, "- ").text)
        assertEquals(MdEdit.Edit("x\n# y", 5, 5), MdEdit.prefixLines("x\ny", 3, 3, "# "))
        assertEquals("[go](https://)", MdEdit.link("go", 0, 2).text)
        assertEquals("Shopping list.md", NoteText.fileName("Shopping list"))
        assertEquals("a.txt", NoteText.fileName("a.txt"))
        assertEquals("a-b.md", NoteText.fileName("a/b"))
        assertEquals(3, NoteText.words(" one two\nthree "))
    }

    @Test
    fun noteDirectionFollowsTheFirstLetter() {
        assertTrue(NoteText.isRtl("سلام دنیا"))
        assertTrue(NoteText.isRtl("# ۱۲ - [ ] خرید **نان** and milk"))
        assertFalse(NoteText.isRtl("Shopping: نان"))
        assertFalse(NoteText.isRtl("123 - ..."))
        assertFalse(NoteText.isRtl(""))
        assertTrue(NoteText.isRtl("---\ntitle: x\ntags: [a]\n---\nیادداشت"))
    }
    @Test fun wikiLinkWrapsSelectionOrSelectsPlaceholderWithoutDeletingLines() {
        assertEquals(
            MdEdit.Edit("a [[برنامه]] b", 4, 10),
            MdEdit.wikiLink("a برنامه b", 8, 2, "Note"),
        )
        assertEquals(MdEdit.Edit("a [[Note]]b", 4, 8), MdEdit.wikiLink("a b", 2, 2, "Note"))
        assertEquals(MdEdit.Edit("a\nb", 0, 3), MdEdit.wikiLink("a\nb", 0, 3, "Note"))
    }

}
