// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.debug

import android.content.Context
import android.os.Bundle
import android.os.Debug
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material3.OutlinedButton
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
import app.nagisumi.voice.models.LlmCatalog
import app.nagisumi.voice.models.LlmModel
import app.nagisumi.voice.models.LlmStore
import app.nagisumi.voice.rewrite.RewriteStyle
import app.nagisumi.voice.rewrite.llm.LlmRewriteEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

/**
 * Debug-only rewrite benchmark (task 086): runs the 20 built-in sample
 * messages in assets/rewrite-samples.txt through every rewrite style with
 * each downloaded LLM (models not downloaded yet are fetched on run, like
 * Voice Bench does for ASR packs), shows output, approximate tokens/s,
 * total ms and peak PSS, lets the owner rate each output 1-5, and exports
 * rewrite-bench-<date>.csv to the app's external files dir. Release
 * sources never include this activity.
 */
class RewriteBenchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NagisumiTheme {
                RewriteBenchScreen()
            }
        }
    }
}

/** Fixed instruction so the CUSTOM style is comparable across models. */
private const val CUSTOM_INSTRUCTION = "Rewrite it as a short announcement."

private data class RewriteRow(
    val model: String,
    val style: RewriteStyle,
    val sample: Int,
    val input: String,
    val output: String,
    val totalMs: Long,
    val tokensPerSecond: Double,
    val peakPssMb: Double,
) {
    val key: String get() = "$model|${style.name}|$sample"

    fun csv(rating: Int?): String = listOf(
        model, style.name.lowercase(Locale.US), sample.toString(),
        totalMs.toString(),
        "%.2f".format(Locale.US, tokensPerSecond),
        "%.1f".format(Locale.US, peakPssMb),
        rating?.toString() ?: "",
        csvField(input), csvField(output),
    ).joinToString(",")
}

private fun csvField(text: String): String =
    "\"" + text.replace("\"", "\"\"").replace("\n", " ") + "\""

/**
 * Rough output-token estimate (the engine does not report a count):
 * about four characters per token for English, at least one.
 */
private fun estimateTokens(text: String): Int = maxOf(1, ceil(text.length / 4.0).toInt())

@Composable
private fun RewriteBenchScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { LlmStore.inFilesDir(context.filesDir) }
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()
    var samples by remember { mutableStateOf<List<String>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var downloadFraction by remember { mutableStateOf<Float?>(null) }
    val selected = remember {
        mutableStateMapOf<String, Boolean>().apply {
            LlmCatalog.all.forEach { put(it.id, true) }
        }
    }
    val rows = remember { mutableStateListOf<RewriteRow>() }
    val ratings = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(context) {
        samples = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("rewrite-samples.txt").bufferedReader().readLines()
                    .map { it.trim() }.filter { it.isNotEmpty() }
            }.getOrDefault(emptyList())
        }
    }

    val runningTemplate = stringResource(R.string.rewrite_bench_progress)
    val doneTemplate = stringResource(R.string.bench_done)
    GlassScreen(
        title = stringResource(R.string.rewrite_bench_title),
        collapsed = collapsed,
    ) { modifier ->
        LazyColumn(
            modifier = modifier,
            state = listState,
            contentPadding = PaddingValues(bottom = NgSpace.xl),
            verticalArrangement = Arrangement.spacedBy(NgSpace.m),
        ) {
            item {
                LargeTitle(
                    title = stringResource(R.string.rewrite_bench_title),
                    subtitle = stringResource(R.string.rewrite_bench_subtitle, samples.size),
                )
            }
            item {
                SectionCard(title = stringResource(R.string.rewrite_bench_models)) {
                    Column(Modifier.padding(horizontal = NgSpace.l, vertical = NgSpace.s)) {
                        LlmCatalog.all.forEach { model ->
                            ModelRow(
                                model = model,
                                checked = selected[model.id] == true,
                                installed = store.isInstalled(model),
                                enabled = !running,
                                onChecked = { selected[model.id] = it },
                            )
                        }
                        val fraction = downloadFraction
                        if (fraction != null) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = NgSpace.l)) {
                    val chosen = LlmCatalog.all.filter { selected[it.id] == true }
                    Button(
                        onClick = {
                            running = true
                            rows.clear()
                            ratings.clear()
                            status = null
                            scope.launch {
                                runCatching {
                                    runRewriteBenchmark(
                                        store, chosen, samples,
                                        onProgress = { done, total ->
                                            status = runningTemplate.format(done, total)
                                        },
                                        onDownload = { downloadFraction = it },
                                    ) { rows.add(it) }
                                }.onSuccess {
                                    status = null
                                }.onFailure { status = it.message }
                                downloadFraction = null
                                running = false
                            }
                        },
                        enabled = !running && samples.isNotEmpty() && chosen.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (running) {
                                    R.string.bench_running
                                } else {
                                    R.string.bench_run
                                },
                            ),
                        )
                    }
                    if (rows.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            exportCsv(context, rows.toList(), ratings.toMap())
                                        }
                                    }.onSuccess { csv ->
                                        status = doneTemplate.format(csv.absolutePath)
                                    }.onFailure { status = it.message }
                                }
                            },
                            enabled = !running,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.rewrite_bench_export))
                        }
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
            items(rows, key = { it.key }) { row ->
                SectionCard(
                    title = stringResource(
                        R.string.rewrite_bench_row_title,
                        row.model, row.style.name.lowercase(Locale.US), row.sample,
                    ),
                ) {
                    Column(Modifier.padding(horizontal = NgSpace.l, vertical = NgSpace.s)) {
                        Text(
                            text = row.input,
                            style = NgType.caption,
                            color = NgColors.TextSecondary,
                        )
                        Text(
                            text = row.output,
                            style = NgType.body,
                            color = NgColors.TextPrimary,
                            modifier = Modifier.padding(top = NgSpace.s),
                        )
                        Text(
                            text = stringResource(
                                R.string.rewrite_bench_metrics,
                                "%.1f".format(Locale.US, row.tokensPerSecond),
                                row.totalMs,
                                "%.0f".format(Locale.US, row.peakPssMb),
                            ),
                            style = NgType.caption,
                            color = NgColors.TextSecondary,
                            modifier = Modifier.padding(top = NgSpace.s),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
                        ) {
                            Text(
                                text = stringResource(R.string.rewrite_bench_rate),
                                style = NgType.caption,
                                color = NgColors.TextSecondary,
                            )
                            for (score in 1..5) {
                                val chosenScore = ratings[row.key] == score
                                if (chosenScore) {
                                    Button(onClick = { ratings[row.key] = score }) {
                                        Text(score.toString())
                                    }
                                } else {
                                    OutlinedButton(onClick = { ratings[row.key] = score }) {
                                        Text(score.toString())
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelRow(
    model: LlmModel,
    checked: Boolean,
    installed: Boolean,
    enabled: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChecked, enabled = enabled)
        Column {
            Text(model.name, style = NgType.body, color = NgColors.TextPrimary)
            Text(
                text = when {
                    installed && model.verified ->
                        stringResource(R.string.bench_pack_installed)
                    installed ->
                        stringResource(R.string.rewrite_bench_unverified)
                    else -> stringResource(
                        R.string.rewrite_bench_download_size,
                        model.downloadBytes / (1024 * 1024),
                    )
                },
                style = NgType.caption,
                color = NgColors.TextSecondary,
            )
        }
    }
}

private suspend fun runRewriteBenchmark(
    store: LlmStore,
    models: List<LlmModel>,
    samples: List<String>,
    onProgress: (Int, Int) -> Unit,
    onDownload: (Float?) -> Unit,
    onRow: (RewriteRow) -> Unit,
) {
    val styles = RewriteStyle.entries
    val total = models.size * styles.size * samples.size
    var done = 0
    for (model in models) {
        if (!store.isInstalled(model)) {
            onDownload(0f)
            store.install(model) { copied ->
                onDownload(
                    if (model.downloadBytes > 0) {
                        (copied.toFloat() / model.downloadBytes).coerceIn(0f, 1f)
                    } else {
                        null
                    },
                )
            }
            onDownload(null)
        }
        val engine = LlmRewriteEngine(store.modelDir(model))
        try {
            for (style in styles) {
                for ((index, sample) in samples.withIndex()) {
                    var peakPssMb = pssMb()
                    val start = System.nanoTime()
                    val result = engine.rewrite(
                        sample,
                        style,
                        if (style == RewriteStyle.CUSTOM) CUSTOM_INSTRUCTION else null,
                    )
                    val totalMs = (System.nanoTime() - start) / 1_000_000
                    peakPssMb = maxOf(peakPssMb, pssMb())
                    val output = when (result) {
                        is Outcome.Ok -> result.value
                        is Outcome.Err -> "ERROR: ${result.message}"
                    }
                    val tokensPerSecond = if (totalMs > 0) {
                        estimateTokens(output) * 1000.0 / totalMs
                    } else {
                        0.0
                    }
                    onRow(
                        RewriteRow(
                            model = model.id,
                            style = style,
                            sample = index + 1,
                            input = sample,
                            output = output,
                            totalMs = totalMs,
                            tokensPerSecond = tokensPerSecond,
                            peakPssMb = peakPssMb,
                        ),
                    )
                    done++
                    onProgress(done, total)
                }
            }
        } finally {
            engine.close()
        }
    }
}

private fun exportCsv(
    context: Context,
    rows: List<RewriteRow>,
    ratings: Map<String, Int>,
): File {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val dir = context.getExternalFilesDir(null) ?: context.filesDir
    val csv = File(dir, "rewrite-bench-$date.csv")
    csv.writeText(
        "model,style,sample,total_ms,tokens_per_s,peak_pss_mb,rating,input,output\n" +
            rows.joinToString("\n") { it.csv(ratings[it.key]) } + "\n",
    )
    return csv
}

private fun pssMb(): Double = Debug.getPss() / 1024.0
