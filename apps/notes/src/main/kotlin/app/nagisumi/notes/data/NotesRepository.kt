// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.OpenableColumns
import android.util.AtomicFile
import app.nagisumi.core.files.FileBackend
import app.nagisumi.core.files.FileNames
import app.nagisumi.core.files.FileNode
import app.nagisumi.core.files.Mime
import app.nagisumi.core.files.NodeKind
import app.nagisumi.core.files.RawFileBackend
import app.nagisumi.core.files.SafFileBackend
import app.nagisumi.notes.R
import app.nagisumi.notes.notes.NoteText
import app.nagisumi.notes.notes.NoteSave
import app.nagisumi.notes.notes.VaultIndex
import app.nagisumi.notes.notes.VaultNote
import app.nagisumi.notes.notes.noteSaveDecision
import app.nagisumi.notes.notes.NoteReferences
import app.nagisumi.notes.notes.noteReferences
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Local and SAF-only note storage. Remote accounts belong to the Files app, not this editor. */
class NotesRepository(private val context: Context) {
    private val resolver = context.contentResolver
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val raw = RawFileBackend()
    private val saf = SafFileBackend(resolver)
    private val indexMutex = kotlinx.coroutines.sync.Mutex()
    private val writeMutex = kotlinx.coroutines.sync.Mutex()
    private data class IndexedNote(
        val modified: Long,
        val size: Long,
        val references: NoteReferences,
    )
    private var cachedRoot: String? = null
    private var cachedLinks = emptyMap<String, IndexedNote>()

    private fun backend(node: FileNode): FileBackend =
        if (node.kind == NodeKind.RAW) raw else saf

    suspend fun currentRoot(): FileNode = withContext(Dispatchers.IO) {
        val saved = prefs.getString(KEY_ROOT, null)
        val granted = grantedTrees().firstOrNull {
            it.treeUri == saved && it.canWrite
        }
        granted ?: appFolder()
    }

    private fun appFolder(): FileNode {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val directory = File(base, APP_FOLDER).apply { mkdirs() }
        return FileNode.raw(directory).copy(name = context.getString(R.string.notes_app_folder))
    }

    /** Ask once, keeping the private app folder as a fallback if the picker is cancelled. */
    suspend fun consumeFolderPrompt(): Boolean = withContext(Dispatchers.IO) {
        if (prefs.getBoolean(KEY_PROMPT_SHOWN, false)) return@withContext false
        prefs.edit().putBoolean(KEY_PROMPT_SHOWN, true).apply()
        true
    }

    suspend fun selectFolder(uri: Uri): FileNode? = withContext(Dispatchers.IO) {
        runCatching {
            resolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        val node = grantedTrees().firstOrNull {
            it.treeUri == uri.toString() && it.canWrite
        } ?: return@withContext null
        prefs.edit().putString(KEY_ROOT, node.treeUri).apply()
        node
    }

    private fun grantedTrees(): List<FileNode> = resolver.persistedUriPermissions
        .filter { it.isReadPermission && DocumentsContract.isTreeUri(it.uri) }
        .map { permission ->
            val documentId = DocumentsContract.getTreeDocumentId(permission.uri)
            val fallback = if (documentId.startsWith("primary")) {
                context.getString(R.string.notes_internal_storage)
            } else {
                documentId
            }
            FileNode(
                kind = NodeKind.SAF,
                id = documentId,
                name = documentId.substringAfter(':').substringAfterLast('/').ifBlank { fallback },
                isDir = true,
                mime = Document.MIME_TYPE_DIR,
                treeUri = permission.uri.toString(),
                canWrite = permission.isWritePermission,
            )
        }

    suspend fun listNotes(
        root: FileNode,
        depth: Int = 4,
        limit: Int = 5000,
    ): List<Pair<FileNode, String>> = withContext(Dispatchers.IO) {
        val out = mutableListOf<Pair<FileNode, String>>()
        val operation = currentCoroutineContext()
        var visited = 0
        val rawRoot = if (root.kind == NodeKind.RAW)
            File(root.id).absoluteFile.toPath().normalize() else null
        val rootPath = if (rawRoot != null)
            runCatching { File(root.id).canonicalFile.toPath() }.getOrNull() else null

        fun walk(directory: FileNode, relative: String, currentDepth: Int) {
            operation.ensureActive()
            if (out.size >= limit || visited >= 50_000) return
            val children = runCatching { backend(directory).list(directory) }
                .getOrDefault(emptyList())
            for (child in children) {
                operation.ensureActive()
                if (out.size >= limit || visited++ >= 50_000) break
                if (rawRoot != null && rootPath != null && child.kind == NodeKind.RAW) {
                    val path = File(child.id).absoluteFile.toPath().normalize()
                    if (!path.startsWith(rawRoot)) continue
                    val intended = rootPath.resolve(rawRoot.relativize(path))
                    val resolved = runCatching { File(child.id).canonicalFile.toPath() }.getOrNull()
                    if (resolved != intended) continue
                }
                if (child.isDir) {
                    if (currentDepth < depth && !child.name.startsWith('.')) {
                        val path = if (relative.isEmpty()) child.name else "$relative/${child.name}"
                        walk(child, path, currentDepth + 1)
                    }
                } else if (child.extension in NoteText.EXTENSIONS) {
                    out += child to relative
                }
            }
        }

        walk(root, "", 0)
        out.sortedByDescending { it.first.modified }
    }

    internal suspend fun vaultIndex(force: Boolean = false): VaultIndex = indexMutex.withLock {
        withContext(Dispatchers.IO) {
            val root = currentRoot()
            val previous = if (!force && root.key == cachedRoot) cachedLinks else emptyMap()
            val next = mutableMapOf<String, IndexedNote>()
            val notes = listNotes(root).filter { NoteText.isMarkdown(it.first.name) }
            var byteBudget = 16_000_000L
            val result = ArrayList<VaultNote>(notes.size)
            for ((node, folder) in notes) {
                currentCoroutineContext().ensureActive()
                val id = node.uri.toString()
                val prior = previous[id]?.takeIf {
                    it.modified == node.modified && it.modified > 0 && it.size == node.size
                }
                val indexed = prior ?: if (byteBudget > 0 && node.size <= byteBudget) {
                    val text = readText(node)
                    if (text == null) null else {
                        byteBudget -= maxOf(node.size, text.length.toLong())
                        IndexedNote(node.modified, node.size, noteReferences(text))
                    }
                } else null
                if (indexed != null) next[id] = indexed
                val path = if (folder.isEmpty()) node.name else "$folder/${node.name}"
                result += VaultNote(
                    id, path, indexed?.references?.links.orEmpty(),
                    indexed?.references?.tags.orEmpty(),
                )
            }
            cachedRoot = root.key
            cachedLinks = next
            VaultIndex(result)
        }
    }

    internal suspend fun writeIfUnchanged(
        node: FileNode,
        expected: String,
        draft: String,
    ): NoteSave = writeMutex.withLock {
        withContext(Dispatchers.IO) {
            val decision = noteSaveDecision(expected, readText(node))
            if (decision != NoteSave.SAVED) return@withContext decision
            if (writeText(node, draft, expected)) NoteSave.SAVED
            else if (noteSaveDecision(expected, readText(node)) == NoteSave.CONFLICT) {
                NoteSave.CONFLICT
            } else NoteSave.FAILED
        }
    }

    internal suspend fun saveDraftCopy(original: FileNode, text: String): FileNode? =
        withContext(Dispatchers.IO) {
            val root = currentRoot()
            val bytes = text.toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_TEXT_BYTES) return@withContext null
            val backend = backend(root)
            val copy = try {
                val names = backend.list(root).map { it.name.lowercase(java.util.Locale.ROOT) }
                    .toHashSet()
                val base = original.name.substringBeforeLast('.')
                val ext = original.extension.ifBlank { "md" }
                val label = context.getString(R.string.editor_draft_copy_name, base, ext)
                val unique = FileNames.unique(label, false) {
                    it.lowercase(java.util.Locale.ROOT) in names
                }
                val created = backend.createFile(root, unique, Mime.guess(unique))
                    ?: return@withContext null
                try {
                    created.second.use { it.write(bytes) }
                    created.first
                } catch (failure: Exception) {
                    runCatching { backend.delete(created.first) }
                    throw failure
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                null
            }
            copy
        }

    suspend fun createNote(root: FileNode, title: String): FileNode? =
        withContext(Dispatchers.IO) {
            val name = NoteText.fileName(title)
            val heading = if (NoteText.isMarkdown(name)) {
                "# ${name.substringBeforeLast('.')}\n\n"
            } else {
                ""
            }
            try {
                val existing = backend(root).list(root).map { it.name.lowercase() }.toSet()
                val unique = FileNames.unique(name, false) { it.lowercase() in existing }
                val (node, output) = backend(root).createFile(root, unique, Mime.guess(unique))
                    ?: return@withContext null
                output.use { it.write(heading.toByteArray(Charsets.UTF_8)) }
                node.copy(isDir = false)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                null
            }
        }

    /** Read at most 2 MB so an arbitrary VIEW intent cannot exhaust app memory. */
    suspend fun readText(node: FileNode): String? = withContext(Dispatchers.IO) {
        try {
            backend(node).openInput(node)?.use { input ->
                val bytes = input.readNBytes(MAX_TEXT_BYTES + 1)
                if (bytes.size > MAX_TEXT_BYTES) {
                    null
                } else {
                    String(bytes, Charsets.UTF_8).removePrefix(BOM)
                }
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            null
        }
    }

    suspend fun writeText(
        node: FileNode,
        text: String,
        expected: String? = null,
    ): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val bytes = text.toByteArray(Charsets.UTF_8)
                if (bytes.size > MAX_TEXT_BYTES) return@withContext false
                if (node.kind == NodeKind.RAW) {
                    // Keep the previous note intact if writing the replacement fails.
                    val file = AtomicFile(File(node.id))
                    val output = file.startWrite()
                    try {
                        output.write(bytes)
                        // The draft is staged; recheck the original just before the atomic swap.
                        if (expected != null && readText(node) != expected) {
                            file.failWrite(output)
                            return@withContext false
                        }
                        file.finishWrite(output)
                    } catch (error: Exception) {
                        file.failWrite(output)
                        throw error
                    }
                    runCatching {
                        MediaScannerConnection.scanFile(context, arrayOf(node.id), null, null)
                    }
                } else {
                    if (expected != null && readText(node) != expected) return@withContext false
                    val output = backend(node).openOutput(node) ?: return@withContext false
                    output.use { it.write(bytes) }
                }
                true
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                false
            }
        }

    suspend fun resolve(uri: Uri): FileNode? = withContext(Dispatchers.IO) {
        when (uri.scheme?.lowercase()) {
            ContentResolver.SCHEME_FILE -> uri.path
                ?.let(::File)
                ?.takeIf { it.isFile }
                ?.let(FileNode::raw)

            ContentResolver.SCHEME_CONTENT -> resolveContent(uri)
            else -> null
        }
    }

    private fun resolveContent(uri: Uri): FileNode? {
        var displayName = ""
        var size = 0L
        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    displayName = cursor.getString(0).orEmpty()
                    if (!cursor.isNull(1)) size = cursor.getLong(1)
                }
            }
        }
        if (uri.authority.isNullOrBlank()) return null
        val fallback = uri.lastPathSegment?.substringAfterLast('/')
            ?: context.getString(R.string.notes_external_file)
        val name = displayName.ifBlank { fallback }
        return FileNode(
            // A single-document grant does not cover a reconstructed tree URI.
            kind = NodeKind.MEDIA,
            id = uri.toString(),
            name = name,
            isDir = false,
            size = size,
            mime = runCatching { resolver.getType(uri) }.getOrNull() ?: Mime.guess(name),
            path = name,
        )
    }

    suspend fun notesDirection(): String = withContext(Dispatchers.IO) {
        prefs.getString(KEY_DIRECTION, DIRECTION_AUTO) ?: DIRECTION_AUTO
    }

    suspend fun setNotesDirection(direction: String) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY_DIRECTION, direction).apply()
    }

    private companion object {
        const val PREFS_NAME = "notes"
        const val KEY_ROOT = "root"
        const val KEY_PROMPT_SHOWN = "folder_prompt_shown"
        const val KEY_DIRECTION = "direction"
        const val APP_FOLDER = "Notes"
        const val DIRECTION_AUTO = "auto"
        const val MAX_TEXT_BYTES = 2_000_000
        val BOM = 0xFEFF.toChar().toString()
    }
}
