// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.notes

import java.util.Locale

internal data class VaultNote(val id: String, val path: String, val links: Set<String>) {
    val title: String get() = path.substringAfterLast('/').substringBeforeLast('.')
}

internal class VaultIndex(val notes: List<VaultNote>) {
    private val paths = notes.groupBy { key(it.path) }
    private val names = notes.groupBy { key(it.path.substringAfterLast('/')) }
    private val ids = notes.associateBy { it.id }

    fun contains(id: String): Boolean = id in ids

    fun resolve(source: String, link: String): List<VaultNote> {
        val from = ids[source] ?: return emptyList()
        val target = link.substringBefore('#').trim()
        if (target.isEmpty()) return if (link.startsWith('#')) listOf(from) else emptyList()
        if (target.any(Char::isISOControl) || ':' in target || '\\' in target) return emptyList()
        if ('/' !in target) return names[key(target)].orEmpty()
        val base = if (target.startsWith("./") || target.startsWith("../"))
            from.path.substringBeforeLast('/', "").split('/').filter { it.isNotEmpty() }
        else emptyList()
        val segments = base.toMutableList()
        for (segment in target.trimStart('/').split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> if (segments.isEmpty()) return emptyList() else segments.removeAt(segments.lastIndex)
                else -> segments += segment
            }
        }
        return paths[key(segments.joinToString("/"))].orEmpty()
    }

    fun backlinks(target: String): List<VaultNote> = notes.filter { note ->
        note.id != target && note.links.any { resolve(note.id, it).singleOrNull()?.id == target }
    }

    private fun key(value: String): String {
        val normalized = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFC)
            .lowercase(Locale.ROOT)
        return normalized.removeSuffix(".md").removeSuffix(".markdown")
    }
}

/** Use the same spans as preview, excluding fenced code, inline code and front matter. */
internal fun wikiTargets(markdown: String): Set<String> {
    if ("[[" !in markdown) return emptySet()
    return buildSet {
        fun scan(text: String) {
            if ("[[" in text) Markdown.inline(text).forEach {
                if (it.wiki) it.link?.trim()?.takeIf(String::isNotEmpty)?.let(::add)
            }
        }
        Markdown.parse(markdown).forEach { block ->
            when (block) {
                is MdBlock.Heading -> scan(block.text)
                is MdBlock.Paragraph -> scan(block.text)
                is MdBlock.ListItem -> scan(block.text)
                is MdBlock.Quote -> scan(block.text)
                is MdBlock.Table -> {
                    block.header.forEach(::scan)
                    block.rows.forEach { it.forEach(::scan) }
                }
                else -> Unit
            }
        }
    }
}

internal enum class NoteSave { SAVED, CONFLICT, FAILED }

/** Never treat a changed or vanished source as the editor's old version. */
internal fun noteSaveDecision(expected: String, onDisk: String?): NoteSave = when {
    onDisk == null -> NoteSave.FAILED
    onDisk != expected -> NoteSave.CONFLICT
    else -> NoteSave.SAVED
}
