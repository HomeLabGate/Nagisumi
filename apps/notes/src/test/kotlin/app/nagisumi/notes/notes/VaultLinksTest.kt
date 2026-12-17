// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultLinksTest {
    @Test fun loopAndBacklinksResolveWithoutRecursing() {
        val first = VaultNote("a", "A.md", setOf("B"))
        val second = VaultNote("b", "B.md", setOf("Folder/C"))
        val third = VaultNote("c", "Folder/C.markdown", setOf("../A"))
        val index = VaultIndex(listOf(first, second, third))
        assertEquals(listOf(second), index.resolve("a", "B"))
        assertEquals(listOf(third), index.resolve("b", "Folder/C"))
        assertEquals(listOf(first), index.resolve("c", "../A"))
        assertEquals(listOf(third), index.backlinks("a"))
        assertEquals(listOf(first), index.backlinks("b"))
        assertEquals(listOf(second), index.backlinks("c"))
    }

    @Test fun duplicatesRequireAPathAndMissingTargetsDoNotResolveElsewhere() {
        val first = VaultNote("a", "A.md", setOf("Guide", "Notes/Guide"))
        val second = VaultNote("n", "Notes/Guide.md", emptySet())
        val third = VaultNote("s", "Study/Guide.md", emptySet())
        val index = VaultIndex(listOf(first, second, third))
        assertEquals(listOf(second, third), index.resolve("a", "Guide"))
        assertEquals(listOf(second), index.resolve("a", "notes/guide.md"))
        assertEquals(listOf(first), index.backlinks("n"))
        assertTrue(index.backlinks("s").isEmpty())
        assertTrue(index.resolve("a", "../Private.md").isEmpty())
        assertTrue(index.resolve("a", "file:///sample/out.md").isEmpty())
        val renamed = VaultIndex(listOf(first, second.copy(path = "Notes/Reference.md"), third))
        assertTrue(renamed.resolve("a", "Notes/Guide").isEmpty())
    }

    @Test fun onlyMarkdownWikilinksAreIndexed() {
        assertEquals(setOf("Chapter"), wikiTargets("""
            ---
            ignored: "[[Frontmatter]]"
            ---
            [[Chapter|Read chapter]] and §.
            `[[Inline code]]`
            ~~~
            [[Fence]]
            ~~~
            \[[Escaped]]
        """.trimIndent()))
    }

    @Test fun changedOrInaccessibleOriginalDoesNotAuthorizeWrite() {
        assertEquals(NoteSave.SAVED, noteSaveDecision("base", "base"))
        assertEquals(NoteSave.CONFLICT, noteSaveDecision("base", "external"))
        assertEquals(NoteSave.FAILED, noteSaveDecision("base", null))
    }
    @Test fun tagSearchIsExactAndScopedToCurrentVault() {
        val source = VaultNote("a", "A.md", emptySet(), setOf("#plan"))
        val matching = VaultNote("b", "Folder/B.md", emptySet(), setOf("#PLAN"))
        val nested = VaultNote("c", "C.md", emptySet(), setOf("#plan/work"))
        val suffix = VaultNote("d", "D.md", emptySet(), setOf("#planning"))
        val index = VaultIndex(listOf(source, matching, nested, suffix))
        assertEquals(listOf(matching), index.notesWithTag("a", "#Plan"))
        assertEquals(listOf(nested), index.notesWithTag("a", "#plan/work"))
        assertEquals(emptyList<VaultNote>(), index.notesWithTag("external", "#plan"))
    }

    @Test fun tagExtractionIgnoresCodeFrontMatterAndLinks() {
        val input = "---\n#private\n---\n\n# Heading #Plan\n\n" +
            "`#inline` [[Plan#section]] [#label](https://example.com)\n\n" +
            "```\n#fenced\n```\n\n> #Plan/Work #برنامه"
        val references = noteReferences(input)
        assertEquals(setOf("#plan", "#plan/work", "#برنامه"), references.tags)
        assertEquals(setOf("Plan#section"), references.links)
    }

}
