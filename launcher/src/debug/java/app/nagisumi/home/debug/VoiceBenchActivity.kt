// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.debug

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Debug
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.nagisumi.core.common.Outcome
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NagisumiTheme
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.voice.asr.AsrEvent
import app.nagisumi.voice.asr.TinyAsrSpeechEngine
import app.nagisumi.voice.core.Wer
import app.nagisumi.voice.models.ModelPack
import app.nagisumi.voice.models.ModelPacks
import app.nagisumi.voice.models.PackStatus
import app.nagisumi.voice.models.PackStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Debug-only ASR benchmark (task 077): runs tinyasr's English packs over a
 * folder of 16 kHz mono WAV clips with a references.txt, in live mode
 * (real-time frames, beam 1) and file mode (whole clip, beam 4), and writes
 * asr-bench-<date>.csv to the app's external files dir. Release sources
 * never include this activity.
 */
class VoiceBenchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NagisumiTheme {
                VoiceBenchScreen()
            }
        }
    }
}

private data class BenchClip(
    val name: String,
    val reference: String,
    val wav: ByteArray,
    val samples: ShortArray,
) {
    val seconds: Double get() = samples.size / 16_000.0
}

private data class BenchRow(
    val pack: String,
    val mode: String,
    val clip: String,
    val rtf: Double,
    val firstPartialMs: Long?,
    val totalMs: Long,
    val loadMs: Long,
    val peakPssMb: Double,
    val wer: Double,
) {
    fun csv(): String = listOf(
        pack, mode, clip,
        "%.3f".format(Locale.US, rtf),
        firstPartialMs?.toString() ?: "",
        totalMs.toString(), loadMs.toString(),
        "%.1f".format(Locale.US, peakPssMb),
        "%.3f".format(Locale.US, wer),
    ).joinToString(",")
}

@Composable
private fun VoiceBenchScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { PackStore.inFilesDir(context.filesDir) }
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    var clips by remember { mutableStateOf<List<BenchClip>>(emptyList()) }
    var folderName by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val selected = remember {
        mutableStateMapOf<String, Boolean>().apply {
            ModelPacks.english.forEach { put(it.id, true) }
        }
    }
    var packStatus by remember { mutableStateOf<Map<String, PackStatus>>(emptyMap()) }
    val rows = remember { mutableStateListOf<BenchRow>() }

    LaunchedEffect(store) { store.status.collect { packStatus = it } }

    val noReferences = stringResource(R.string.bench_no_references)
    val pickFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { readClips(context, uri) } }
                .onSuccess { loaded ->
                    clips = loaded
                    folderName = uri.lastPathSegment
                    status = if (loaded.isEmpty()) noReferences else null
                }
                .onFailure { status = it.message }
        }
    }

    val doneTemplate = stringResource(R.string.bench_done)
    GlassScreen(title = stringResource(R.string.bench_title), collapsed = collapsed) { modifier ->
        LazyColumn(
            modifier = modifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xl),
            verticalArrangement = Arrangement.spacedBy(NgSpace.m),
        ) {
            item {
                LargeTitle(
                    title = stringResource(R.string.bench_title),
                    subtitle = stringResource(R.string.bench_subtitle),
                )
            }
            item {
                SectionCard(title = stringResource(R.string.bench_clips)) {
                    Column(Modifier.padding(horizontal = NgSpace.l, vertical = NgSpace.s)) {
                        val folder = folderName
                        Text(
                            text = if (folder == null) {
                                stringResource(R.string.bench_no_folder)
                            } else {
                                stringResource(R.string.bench_folder, folder, clips.size)
                            },
                            style = NgType.body,
                            color = NgColors.TextSecondary,
                        )
                        Button(onClick = { pickFolder.launch(null) }, enabled = !running) {
                            Text(stringResource(R.string.bench_pick_folder))
                        }
                    }
                }
            }
            item {
                SectionCard(title = stringResource(R.string.bench_packs)) {
                    Column(Modifier.padding(horizontal = NgSpace.l, vertical = NgSpace.s)) {
                        ModelPacks.english.forEach { pack ->
                            PackRow(
                                pack = pack,
                                checked = selected[pack.id] == true,
                                status = packStatus[pack.id],
                                enabled = !running,
                                onChecked = { selected[pack.id] = it },
                            )
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = NgSpace.l)) {
                    val chosen = ModelPacks.english.filter { selected[it.id] == true }
                    Button(
                        onClick = {
                            running = true
                            rows.clear()
                            status = null
                            scope.launch {
                                runCatching {
                                    runBenchmark(context, store, chosen, clips) { rows.add(it) }
                                }.onSuccess { csv ->
                                    status = doneTemplate.format(csv.absolutePath)
                                }.onFailure { status = it.message }
                                running = false
                            }
                        },
                        enabled = !running && clips.isNotEmpty() && chosen.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (running) R.string.bench_running else R.string.bench_run,
                            ),
                        )
                    }
                    val message = status
                    if (message != null) {
                        Text(
                            text = message,
                            style = NgType.caption,
                            color = NgColors.TextSecondary,
                            modifier = Modifier.padding(top = NgSpace.s),
                        )
                    }
                }
            }
            if (rows.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.bench_table_header),
                        style = NgType.caption,
                        color = NgColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = NgSpace.l),
                    )
                }
                items(rows) { row ->
                    Text(
                        text = row.csv(),
                        style = NgType.caption,
                        color = NgColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = NgSpace.l),
                    )
                }
            }
        }
    }
}

@Composable
private fun PackRow(
    pack: ModelPack,
    checked: Boolean,
    status: PackStatus?,
    enabled: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = onChecked, enabled = enabled)
            Column {
                Text(pack.id, style = NgType.body, color = NgColors.TextPrimary)
                Text(
                    text = when (status) {
                        is PackStatus.Installed -> stringResource(R.string.bench_pack_installed)
                        is PackStatus.Downloading -> stringResource(
                            R.string.bench_pack_downloading,
                            (status.fraction * 100).toInt(),
                        )
                        is PackStatus.Failed -> status.message
                        else -> ModelPacks.formatMb(pack.downloadBytes)
                    },
                    style = NgType.caption,
                    color = NgColors.TextSecondary,
                )
            }
        }
        if (status is PackStatus.Downloading) {
            LinearProgressIndicator(
                progress = { status.fraction },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Reads references.txt and its WAV clips from the picked tree. */
private fun readClips(context: Context, treeUri: Uri): List<BenchClip> {
    val resolver = context.contentResolver
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
        treeUri,
        DocumentsContract.getTreeDocumentId(treeUri),
    )
    val files = mutableMapOf<String, Uri>()
    resolver.query(
        childrenUri,
        arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        ),
        null, null, null,
    )?.use { cursor ->
        while (cursor.moveToNext()) {
            val name = cursor.getString(1) ?: continue
            files[name] = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0))
        }
    }
    val referencesUri = files["references.txt"] ?: return emptyList()
    val references = resolver.openInputStream(referencesUri)?.bufferedReader()?.readLines()
        ?: return emptyList()
    return references.mapNotNull { line ->
        val parts = line.split('\t', limit = 2)
        if (parts.size < 2) return@mapNotNull null
        val name = parts[0].trim()
        val uri = files[name] ?: return@mapNotNull null
        val wav = resolver.openInputStream(uri)?.readBytes() ?: return@mapNotNull null
        BenchClip(name, parts[1].trim(), wav, wavSamples(wav))
    }
}

/** PCM16 samples from a WAV's data chunk (16 kHz mono assumed, as recorded). */
private fun wavSamples(wav: ByteArray): ShortArray {
    var offset = 12
    while (offset + 8 <= wav.size) {
        val id = String(wav, offset, 4, Charsets.US_ASCII)
        val len = ByteBuffer.wrap(wav, offset + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
        if (id == "data") {
            val start = offset + 8
            val shorts = ByteBuffer.wrap(wav, start, minOf(len, wav.size - start))
                .order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            return ShortArray(shorts.remaining()) { shorts.get(it) }
        }
        offset += 8 + len + (len % 2)
    }
    return ShortArray(0)
}

private suspend fun runBenchmark(
    context: Context,
    store: PackStore,
    packs: List<ModelPack>,
    clips: List<BenchClip>,
    onRow: (BenchRow) -> Unit,
): File {
    val rows = mutableListOf<BenchRow>()
    for (pack in packs) {
        if (!store.isInstalled(pack)) {
            store.download(pack)?.join()
            val status = store.statusOf(pack.id)
            if (status is PackStatus.Failed) throw IOException("${pack.id}: ${status.message}")
            if (!store.isInstalled(pack)) throw IOException("${pack.id}: download did not finish")
        }
        val engine = TinyAsrSpeechEngine(store, pack.id, beam = 1)
        try {
            var peakPssMb = pssMb()
            val loadStart = System.nanoTime()
            when (val prepared = engine.prepare()) {
                is Outcome.Err -> throw IOException("${pack.id}: ${prepared.message}")
                is Outcome.Ok -> Unit
            }
            val loadMs = elapsedMs(loadStart)
            peakPssMb = maxOf(peakPssMb, pssMb())
            for (clip in clips) {
                val live = runLive(engine, clip)
                peakPssMb = maxOf(peakPssMb, live.peakPssMb, pssMb())
                rows += BenchRow(
                    pack.id, "live", clip.name,
                    rtf(live.totalMs, clip), live.firstPartialMs, live.totalMs,
                    loadMs, peakPssMb, Wer.compute(clip.reference, live.text),
                ).also(onRow)

                val fileStart = System.nanoTime()
                val text = when (val result = engine.transcribeWav(clip.wav, beam = 4)) {
                    is Outcome.Err -> throw IOException("${pack.id}: ${result.message}")
                    is Outcome.Ok -> result.value
                }
                val totalMs = elapsedMs(fileStart)
                peakPssMb = maxOf(peakPssMb, pssMb())
                rows += BenchRow(
                    pack.id, "file", clip.name,
                    rtf(totalMs, clip), null, totalMs,
                    loadMs, peakPssMb, Wer.compute(clip.reference, text),
                ).also(onRow)
            }
        } finally {
            engine.release()
        }
    }
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val dir = context.getExternalFilesDir(null) ?: context.filesDir
    val csv = File(dir, "asr-bench-$date.csv")
    withContext(Dispatchers.IO) {
        csv.writeText(
            "pack,mode,clip,rtf,first_partial_ms,total_ms,load_ms,peak_pss_mb,wer\n" +
                rows.joinToString("\n") { it.csv() } + "\n",
        )
    }
    return csv
}

private data class LiveResult(
    val text: String,
    val firstPartialMs: Long?,
    val totalMs: Long,
    val peakPssMb: Double,
)

/** Feeds the clip in 20 ms frames in real time through a live session (beam 1). */
private suspend fun runLive(engine: TinyAsrSpeechEngine, clip: BenchClip): LiveResult {
    val frameSamples = 320 // 20 ms at 16 kHz
    var peakPssMb = pssMb()
    val start = System.nanoTime()
    var firstPartialMs: Long? = null
    var finalText = ""
    val frames = flow {
        var index = 0
        while (index < clip.samples.size) {
            val end = minOf(index + frameSamples, clip.samples.size)
            emit(clip.samples.copyOfRange(index, end))
            peakPssMb = maxOf(peakPssMb, pssMb())
            index = end
            // Pace against the clock so feeding stays real time, not faster.
            val dueMs = index * 1000L / 16_000
            val waitMs = dueMs - elapsedMs(start)
            if (waitMs > 0) delay(waitMs)
        }
    }
    engine.transcribe(frames).collect { event ->
        when (event) {
            is AsrEvent.Partial, is AsrEvent.Commit ->
                if (firstPartialMs == null) firstPartialMs = elapsedMs(start)
            is AsrEvent.Final -> finalText = event.text
            is AsrEvent.Error -> throw IOException(event.message)
            is AsrEvent.EndOfTurn -> Unit
        }
    }
    return LiveResult(finalText, firstPartialMs, elapsedMs(start), peakPssMb)
}

private fun rtf(totalMs: Long, clip: BenchClip): Double =
    if (clip.seconds <= 0) 0.0 else totalMs / 1000.0 / clip.seconds

private fun elapsedMs(startNanos: Long): Long = (System.nanoTime() - startNanos) / 1_000_000

private fun pssMb(): Double = Debug.getPss() / 1024.0
