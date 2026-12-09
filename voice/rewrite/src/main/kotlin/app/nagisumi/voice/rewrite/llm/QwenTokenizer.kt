// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.rewrite.llm

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.Normalizer
import java.util.regex.Pattern

/**
 * Minimal byte-level BPE tokenizer for the Qwen3 `tokenizer.json` shipped in
 * the model directory. ONNX Runtime GenAI's Android AAR is not published to
 * Maven Central (Java/Android requires a source build), so the rewrite engine
 * runs the GenAI-format export on ONNX Runtime directly and tokenizes here.
 * Supports the Qwen profile: added/special tokens, an optional NFC
 * normalizer, the Split pre-tokenizer pattern from the file, and BPE merges.
 */
internal class QwenTokenizer private constructor(
    private val vocab: Map<String, Int>,
    private val merges: Map<Pair<String, String>, Int>,
    private val added: List<AddedToken>,
    private val pattern: Pattern?,
    private val normalizeNfc: Boolean,
) {
    data class AddedToken(val content: String, val id: Int, val special: Boolean)

    private val idToToken: Map<Int, String> = vocab.entries.associate { (token, id) -> id to token }
    private val addedById: Map<Int, AddedToken> = added.associateBy { it.id }
    private val cache = LinkedHashMap<String, List<Int>>()

    fun addedTokenId(content: String): Int? = added.firstOrNull { it.content == content }?.id

    fun encode(text: String): List<Int> {
        val out = mutableListOf<Int>()
        var index = 0
        while (index < text.length) {
            val match = nextAdded(text, index)
            if (match == null) {
                out += encodeOrdinary(text.substring(index))
                break
            }
            val (start, token) = match
            if (start > index) out += encodeOrdinary(text.substring(index, start))
            out += token.id
            index = start + token.content.length
        }
        return out
    }

    fun decode(ids: List<Int>, skipSpecial: Boolean = true): String {
        val out = StringBuilder()
        val bytes = ByteArrayOutputStream()
        fun flush() {
            if (bytes.size() > 0) {
                out.append(bytes.toString(Charsets.UTF_8.name()))
                bytes.reset()
            }
        }
        for (id in ids) {
            val addedToken = addedById[id]
            if (addedToken != null) {
                flush()
                if (!skipSpecial || !addedToken.special) out.append(addedToken.content)
                continue
            }
            val token = idToToken[id] ?: continue
            var byteLevel = true
            for (char in token) {
                val byte = charToByte[char]
                if (byte == null) {
                    byteLevel = false
                    break
                }
                bytes.write(byte)
            }
            if (!byteLevel) {
                flush()
                out.append(token)
            }
        }
        flush()
        return out.toString()
    }

    private fun nextAdded(text: String, from: Int): Pair<Int, AddedToken>? {
        var best: Pair<Int, AddedToken>? = null
        for (token in added) {
            val start = text.indexOf(token.content, from)
            if (start < 0) continue
            val current = best
            if (current == null || start < current.first ||
                (start == current.first && token.content.length > current.second.content.length)
            ) {
                best = start to token
            }
        }
        return best
    }

    private fun encodeOrdinary(text: String): List<Int> {
        if (text.isEmpty()) return emptyList()
        val normalized = if (normalizeNfc) {
            Normalizer.normalize(text, Normalizer.Form.NFC)
        } else {
            text
        }
        val pieces = mutableListOf<String>()
        val regex = pattern
        if (regex == null) {
            pieces += normalized
        } else {
            var last = 0
            val matcher = regex.matcher(normalized)
            while (matcher.find()) {
                if (matcher.start() > last) {
                    pieces += normalized.substring(last, matcher.start())
                }
                if (matcher.end() > matcher.start()) pieces += matcher.group()
                last = matcher.end()
            }
            if (last < normalized.length) pieces += normalized.substring(last)
            if (pieces.isEmpty()) pieces += normalized
        }
        return pieces.flatMap { encodePiece(it) }
    }

    private fun encodePiece(piece: String): List<Int> {
        cache[piece]?.let { return it }
        var symbols = piece.toByteArray(Charsets.UTF_8).map { byte ->
            byteToChar[byte.toInt() and 0xFF].toString()
        }
        while (symbols.size > 1) {
            var bestRank = Int.MAX_VALUE
            var bestPair: Pair<String, String>? = null
            for (i in 0 until symbols.size - 1) {
                val pair = symbols[i] to symbols[i + 1]
                val rank = merges[pair] ?: continue
                if (rank < bestRank) {
                    bestRank = rank
                    bestPair = pair
                }
            }
            val pair = bestPair ?: break
            val merged = mutableListOf<String>()
            var i = 0
            while (i < symbols.size) {
                if (i < symbols.size - 1 && symbols[i] == pair.first &&
                    symbols[i + 1] == pair.second
                ) {
                    merged += pair.first + pair.second
                    i += 2
                } else {
                    merged += symbols[i]
                    i += 1
                }
            }
            symbols = merged
        }
        val ids = symbols.map { symbol ->
            vocab[symbol] ?: error("tokenizer vocab is missing symbol: $symbol")
        }
        if (cache.size >= MAX_CACHE) cache.clear()
        cache[piece] = ids
        return ids
    }

    companion object {
        private const val MAX_CACHE = 4096

        // GPT-2/Qwen byte-to-unicode mapping: printable bytes map to
        // themselves, the rest to code points from 256 up.
        private val byteToChar: CharArray = run {
            val printable = (33..126).toList() + (161..172).toList() + (174..255).toList()
            val mapped = printable.toMutableList()
            var next = 0
            for (byte in 0..255) {
                if (byte !in printable) {
                    mapped += 256 + next
                    next += 1
                }
            }
            CharArray(256) { byte ->
                val index = printable.indexOf(byte)
                if (index >= 0) {
                    mapped[index].toChar()
                } else {
                    // Bytes outside the printable set were appended in order.
                    val appended = (0..255).filter { it !in printable }
                    mapped[printable.size + appended.indexOf(byte)].toChar()
                }
            }
        }
        private val charToByte: Map<Char, Int> =
            byteToChar.withIndex().associate { (byte, char) -> char to byte }

        fun fromFile(file: File): QwenTokenizer = fromJson(file.readText())

        fun fromJson(json: String): QwenTokenizer {
            val root = JSONObject(json)
            val model = root.getJSONObject("model")
            val vocabJson = model.getJSONObject("vocab")
            val vocab = mutableMapOf<String, Int>()
            val keys = vocabJson.keys()
            while (keys.hasNext()) {
                val token = keys.next()
                vocab[token] = vocabJson.getInt(token)
            }
            val merges = mutableMapOf<Pair<String, String>, Int>()
            val mergesJson = model.optJSONArray("merges") ?: JSONArray()
            for (i in 0 until mergesJson.length()) {
                val entry = mergesJson.get(i)
                val pair = when (entry) {
                    is JSONArray -> entry.getString(0) to entry.getString(1)
                    else -> {
                        val text = entry.toString()
                        val split = text.indexOf(' ')
                        require(split > 0) { "bad BPE merge entry" }
                        text.substring(0, split) to text.substring(split + 1)
                    }
                }
                merges.putIfAbsent(pair, i)
            }
            val added = mutableListOf<AddedToken>()
            val addedJson = root.optJSONArray("added_tokens") ?: JSONArray()
            for (i in 0 until addedJson.length()) {
                val token = addedJson.getJSONObject(i)
                added += AddedToken(
                    content = token.getString("content"),
                    id = token.getInt("id"),
                    special = token.optBoolean("special", false),
                )
            }
            added.sortByDescending { it.content.length }
            return QwenTokenizer(
                vocab = vocab,
                merges = merges,
                added = added,
                pattern = findSplitPattern(root.optJSONObject("pre_tokenizer")),
                normalizeNfc = hasNfc(root.optJSONObject("normalizer")),
            )
        }

        private fun findSplitPattern(node: JSONObject?): Pattern? {
            if (node == null) return null
            if (node.optString("type") == "Split") {
                val pattern = node.opt("pattern")
                val text = when (pattern) {
                    is JSONObject -> pattern.optString("String")
                        .ifEmpty { pattern.optString("Regex") }
                    else -> pattern?.toString().orEmpty()
                }
                if (text.isNotEmpty()) {
                    return Pattern.compile(text, Pattern.UNICODE_CHARACTER_CLASS)
                }
            }
            val children = node.optJSONArray("pretokenizers") ?: return null
            for (i in 0 until children.length()) {
                findSplitPattern(children.optJSONObject(i))?.let { return it }
            }
            return null
        }

        private fun hasNfc(node: JSONObject?): Boolean {
            if (node == null) return false
            if (node.optString("type") == "NFC") return true
            val children = node.optJSONArray("normalizers") ?: return false
            for (i in 0 until children.length()) {
                if (hasNfc(children.optJSONObject(i))) return true
            }
            return false
        }
    }
}
