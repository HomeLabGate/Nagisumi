// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.models

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Downloads LLM model directories into app-private storage
 * ([dir], normally filesDir/models/llm/, see [inFilesDir]) with
 * [VerifiedDownloader]. A model counts as installed only when every catalog
 * file is present and the completion marker exists, so an interrupted
 * download never looks usable. Every file is checked against the SHA-256
 * pinned in [LlmCatalog] for the model's pinned Hugging Face revision.
 */
class LlmStore(
    private val dir: File,
    private val downloader: VerifiedDownloader = VerifiedDownloader(),
) {
    fun modelDir(model: LlmModel): File = File(dir, model.id)

    fun isInstalled(model: LlmModel): Boolean {
        val target = modelDir(model)
        return File(target, MARKER).isFile &&
            model.files.all { File(target, it.name).isFile }
    }

    /** Downloads [model] (suspends), reporting copied bytes of [LlmModel.downloadBytes]. */
    suspend fun install(model: LlmModel, onProgress: (Long) -> Unit = {}): File =
        withContext(Dispatchers.IO) {
            val target = modelDir(model)
            target.mkdirs()
            File(target, MARKER).delete()
            var done = 0L
            for (file in model.files) {
                currentCoroutineContext().ensureActive()
                val base = done
                val targetFile = File(target, file.name)
                downloader.download(file.url, file.sha256, targetFile) { n ->
                    onProgress(base + n)
                }
                done = base + file.bytes
                onProgress(done)
            }
            File(target, MARKER).writeText(model.id)
            target
        }

    fun delete(model: LlmModel) {
        modelDir(model).deleteRecursively()
    }

    companion object {
        private const val MARKER = ".complete"

        /** The store under filesDir/models/llm/, where LLM models live on the phone. */
        fun inFilesDir(filesDir: File): LlmStore = LlmStore(File(filesDir, "models/llm"))
    }
}
