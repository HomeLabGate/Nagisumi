// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.notes

/** A small, dependency-free Markdown reader for the note preview. Pure Kotlin, unit-tested. */
sealed interface MdBlock {
    data class FrontMatter(val text: String) : MdBlock
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class ListItem(
        val text: String,
        val indent: Int,
        val ordered: Int?,
        val checked: Boolean?,
    ) : MdBlock

    data class Quote(val text: String) : MdBlock
    data class Code(val lang: String, val text: String) : MdBlock
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock
    data object Rule : MdBlock
}

data class MdSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val strike: Boolean = false,
    val link: String? = null,
    val wiki: Boolean = false,
    val tag: Boolean = false,
)

object Markdown {
    private val heading = Regex("^(#{1,6})\\s+(.*?)\\s*#*\\s*$")
    private val bullet = Regex("^(\\s*)[-*+]\\s+(?:\\[([ xX])]\\s+)?(.*)$")
    private val ordered = Regex("^(\\s*)(\\d{1,9})[.)]\\s+(.*)$")
    private val rule = Regex("^\\s{0,3}([-*_])(\\s*\\1){2,}\\s*$")
    private val fence = Regex("^\\s{0,3}(```+|~~~+)\\s*([\\w+-]*).*$")
    private val tableSep = Regex(
        "^\\s*\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)*\\|?\\s*$",
    )

    fun parse(src: String): List<MdBlock> {
        val lines = src.replace("\r\n", "\n").split('\n')
        val out = mutableListOf<MdBlock>()
        var i = 0
        if (lines.firstOrNull()?.trim() == "---") {
            val end = (1 until lines.size).firstOrNull {
                lines[it].trim() == "---" || lines[it].trim() == "..."
            }
            if (end != null) {
                out += MdBlock.FrontMatter(lines.subList(1, end).joinToString("\n"))
                i = end + 1
            }
        }
        val para = StringBuilder()
        fun flush() {
            if (para.isNotEmpty()) {
                out += MdBlock.Paragraph(para.toString().trim())
                para.clear()
            }
        }
        while (i < lines.size) {
            val line = lines[i]
            val f = fence.matchEntire(line)
            val hm = heading.matchEntire(line)
            val bm = bullet.matchEntire(line)
            val om = ordered.matchEntire(line)
            when {
                line.isBlank() -> flush()
                f != null -> {
                    flush()
                    val marker = f.groupValues[1]
                    val body = mutableListOf<String>()
                    i++
                    while (i < lines.size && !lines[i].trimStart().startsWith(marker)) {
                        body += lines[i]
                        i++
                    }
                    out += MdBlock.Code(f.groupValues[2], body.joinToString("\n"))
                }

                hm != null -> {
                    flush()
                    out += MdBlock.Heading(hm.groupValues[1].length, hm.groupValues[2])
                }

                rule.matches(line) -> {
                    flush()
                    out += MdBlock.Rule
                }

                line.trimStart().startsWith(">") -> {
                    flush()
                    val body = mutableListOf<String>()
                    while (i < lines.size && lines[i].trimStart().startsWith(">")) {
                        body += lines[i].trimStart().removePrefix(">").removePrefix(" ")
                        i++
                    }
                    out += MdBlock.Quote(body.joinToString("\n"))
                    continue
                }

                bm != null -> {
                    flush()
                    val box = bm.groupValues[2]
                    out += MdBlock.ListItem(
                        text = bm.groupValues[3],
                        indent = indentOf(bm.groupValues[1]),
                        ordered = null,
                        checked = if (box.isEmpty()) null else box != " ",
                    )
                }

                om != null -> {
                    flush()
                    out += MdBlock.ListItem(
                        text = om.groupValues[3],
                        indent = indentOf(om.groupValues[1]),
                        ordered = om.groupValues[2].toInt(),
                        checked = null,
                    )
                }

                '|' in line && i + 1 < lines.size && tableSep.matches(lines[i + 1]) -> {
                    flush()
                    val header = cells(line)
                    i += 2
                    val rows = mutableListOf<List<String>>()
                    while (i < lines.size && '|' in lines[i] && lines[i].isNotBlank()) {
                        rows += cells(lines[i])
                        i++
                    }
                    out += MdBlock.Table(header, rows)
                    continue
                }

                else -> {
                    if (para.isNotEmpty()) {
                        para.append(if (line.endsWith("  ")) "\n" else " ")
                    }
                    para.append(line.trim())
                }
            }
            i++
        }
        flush()
        return out
    }

    private fun indentOf(ws: String) = ws.replace("\t", "    ").length / 2

    private fun cells(line: String) = line.trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split('|')
        .map { it.trim() }

    /** Inline spans: bold, italic, code, strike, links, wikilinks and tags. */
    fun inline(text: String): List<MdSpan> {
        val out = mutableListOf<MdSpan>()
        val buf = StringBuilder()
        var bold = false
        var italic = false
        var strike = false

        fun emit(span: MdSpan? = null) {
            if (buf.isNotEmpty()) {
                out += MdSpan(buf.toString(), bold, italic, strike = strike)
                buf.clear()
            }
            if (span != null) out += span
        }

        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == '\\' && i + 1 < text.length &&
                    text[i + 1] in "\\`*_{}[]()#+-.!~|<>" -> {
                    buf.append(text[i + 1])
                    i += 2
                    continue
                }

                c == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i) {
                        emit(MdSpan(text.substring(i + 1, end), code = true))
                        i = end + 1
                        continue
                    }
                }

                text.startsWith("[[", i) -> {
                    val end = text.indexOf("]]", i + 2)
                    if (end > i) {
                        val inner = text.substring(i + 2, end)
                        emit(
                            MdSpan(
                                text = inner.substringAfter('|'),
                                bold = bold,
                                italic = italic,
                                wiki = true,
                                link = inner.substringBefore('|'),
                            ),
                        )
                        i = end + 2
                        continue
                    }
                }

                c == '[' -> {
                    val close = text.indexOf("](", i + 1)
                    val end = if (close > 0) text.indexOf(')', close + 2) else -1
                    if (close > 0 && end > 0 && '\n' !in text.substring(i, end)) {
                        val link = text.substring(close + 2, end).trim().substringBefore(' ')
                        emit(
                            MdSpan(
                                text = text.substring(i + 1, close),
                                bold = bold,
                                italic = italic,
                                strike = strike,
                                link = link,
                            ),
                        )
                        i = end + 1
                        continue
                    }
                }

                c == '<' && (text.startsWith("<http://", i) || text.startsWith("<https://", i)) -> {
                    val end = text.indexOf('>', i)
                    if (end > 0) {
                        val url = text.substring(i + 1, end)
                        emit(MdSpan(url, link = url))
                        i = end + 1
                        continue
                    }
                }

                text.startsWith("**", i) || text.startsWith("__", i) -> {
                    emit()
                    bold = !bold
                    i += 2
                    continue
                }

                text.startsWith("~~", i) -> {
                    emit()
                    strike = !strike
                    i += 2
                    continue
                }

                c == '*' || (c == '_' && isUnderscoreDelimiter(text, i, italic)) -> {
                    emit()
                    italic = !italic
                    i++
                    continue
                }

                c == '#' && (i == 0 || text[i - 1].isWhitespace()) &&
                    i + 1 < text.length &&
                    (text[i + 1].isLetter() || text[i + 1] == '/') -> {
                    var end = i + 1
                    while (end < text.length &&
                        (text[end].isLetterOrDigit() || text[end] in "_-/")
                    ) {
                        end++
                    }
                    emit(MdSpan(text.substring(i, end), tag = true))
                    i = end
                    continue
                }
            }
            buf.append(c)
            i++
        }
        emit()
        return out
    }
}

/**
 * An underscore opens italics only when it does not follow a letter or digit
 * (snake_case stays literal) and closes them only when no letter or digit
 * follows, so "_word_" is italic while "a_b_c" is not.
 */
internal fun isUnderscoreDelimiter(text: String, i: Int, italicOpen: Boolean): Boolean =
    if (italicOpen) {
        i + 1 >= text.length || !text[i + 1].isLetterOrDigit()
    } else {
        i == 0 || !text[i - 1].isLetterOrDigit()
    }

/** Formatting-toolbar edits on a text + selection. Pure; returns new text and selection. */
object MdEdit {
    data class Edit(val text: String, val start: Int, val end: Int)

    fun wrap(
        text: String,
        start: Int,
        end: Int,
        marker: String,
        placeholder: String = "text",
    ): Edit {
        val s = minOf(start, end).coerceIn(0, text.length)
        val e = maxOf(start, end).coerceIn(0, text.length)
        val selection = text.substring(s, e)
        if (selection.length >= 2 * marker.length &&
            selection.startsWith(marker) && selection.endsWith(marker)
        ) {
            val inner = selection.substring(marker.length, selection.length - marker.length)
            return Edit(text.replaceRange(s, e, inner), s, s + inner.length)
        }
        val body = selection.ifEmpty { placeholder }
        val out = text.replaceRange(s, e, marker + body + marker)
        return Edit(out, s + marker.length, s + marker.length + body.length)
    }

    /** Toggles [prefix] on every line touched by the selection. */
    fun prefixLines(text: String, start: Int, end: Int, prefix: String): Edit {
        val s = minOf(start, end).coerceIn(0, text.length)
        val e = maxOf(start, end).coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', s - 1).let { if (it < 0) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', e).let { if (it < 0) text.length else it }
        val lines = text.substring(lineStart, lineEnd).split('\n')
        val remove = lines.all { it.startsWith(prefix) }
        val changed = lines.joinToString("\n") {
            if (remove) it.removePrefix(prefix) else prefix + it
        }
        val delta = changed.length - (lineEnd - lineStart)
        val out = text.replaceRange(lineStart, lineEnd, changed)
        return if (lines.size == 1) {
            val shift = if (remove) -prefix.length else prefix.length
            Edit(
                text = out,
                start = (s + shift).coerceIn(lineStart, out.length),
                end = (e + shift).coerceIn(lineStart, out.length),
            )
        } else {
            Edit(out, lineStart, lineEnd + delta)
        }
    }

    fun wikiLink(text: String, start: Int, end: Int, placeholder: String): Edit {
        val s = minOf(start, end).coerceIn(0, text.length)
        val e = maxOf(start, end).coerceIn(0, text.length)
        val selected = text.substring(s, e)
        // Wiki links are inline. Do not turn a multiline selection into broken markup.
        if (selected.any { it == '\n' || it == '\r' || it == '[' || it == ']' }) {
            return Edit(text, s, e)
        }
        val target = selected.ifBlank { placeholder }
        return Edit(text.replaceRange(s, e, "[[$target]]"), s + 2, s + 2 + target.length)
    }

    fun link(text: String, start: Int, end: Int): Edit {
        val s = minOf(start, end)
        val e = maxOf(start, end)
        val label = text.substring(s, e).ifEmpty { "link" }
        val out = text.replaceRange(s, e, "[$label](https://)")
        val urlStart = s + label.length + 3
        return Edit(out, urlStart, urlStart + "https://".length)
    }
}

object NoteText {
    val EXTENSIONS = setOf("md", "markdown", "txt", "text", "log")

    fun isNote(name: String) = name.substringAfterLast('.', "").lowercase() in EXTENSIONS

    fun isMarkdown(name: String) =
        name.substringAfterLast('.', "").lowercase() in setOf("md", "markdown")

    fun words(text: String): Int = Regex("\\S+").findAll(text).count()

    /** Detect direction from the first directional letter, skipping markup and digits. */
    fun isRtl(text: String): Boolean {
        // Obsidian front matter often starts with English keys even for RTL notes.
        val body = if (text.startsWith("---\n")) {
            text.indexOf("\n---", 4).let {
                if (it < 0) text else text.substring(it + 4)
            }
        } else {
            text
        }
        for (ch in body) {
            when (Character.getDirectionality(ch)) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true

                Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            }
        }
        return false
    }

    /** "Shopping list" becomes "Shopping list.md"; an existing note extension is kept. */
    fun fileName(title: String): String {
        val cleaned = title.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "-")
            .ifBlank { "Untitled" }
        return if (isNote(cleaned)) cleaned else "$cleaned.md"
    }
}
