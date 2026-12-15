// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

import android.content.ComponentName
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgGlass
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.files.FileNode
import app.nagisumi.office.DocBlock
import app.nagisumi.office.Docx
import app.nagisumi.office.MainActivity
import app.nagisumi.office.OfficeFormat
import app.nagisumi.office.OfficeIo
import app.nagisumi.office.OfficeLocation
import app.nagisumi.office.OfficeOpenRequest
import app.nagisumi.office.OoxmlPackage
import app.nagisumi.office.Pptx
import app.nagisumi.office.R
import app.nagisumi.office.Xlsx
import java.io.File
import java.util.zip.ZipException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class OpenDocument(val node: FileNode, val format: OfficeFormat?, val file: File?)

internal suspend fun <T> officeResult(read: suspend () -> T): Result<T> = try {
    Result.success(read())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Result.failure(failure)
}

@Composable
internal fun DocumentScreen(
    office: OfficeIo,
    request: OfficeOpenRequest,
    onBack: () -> Unit,
    onOpen: (OfficeOpenRequest) -> Unit,
) {
    val fallbackTitle = stringResource(R.string.office_title)
    val openElsewhere = stringResource(R.string.office_open_elsewhere)
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onOpen(OfficeOpenRequest(it, null, true)) }
    }
    val result by produceState<Result<OpenDocument>?>(null, request.uri, request.mime) {
        value = officeResult {
            withContext(Dispatchers.IO) {
                val node = office.nodeFor(request.uri, request.mime, request.writable)
                val format = OfficeFormat.detect(node.name) ?: OfficeFormat.fromMime(node.mime)
                val file = when (format) {
                    OfficeFormat.PDF, OfficeFormat.DOCX, OfficeFormat.XLSX, OfficeFormat.PPTX ->
                        office.localFile(node)
                    else -> null
                }
                OpenDocument(node, format, file)
            }
        }
    }
    val loaded = result
    val document = loaded?.getOrNull()
    if (document == null) {
        OfficeViewer(fallbackTitle, onBack) {
            if (loaded == null) ViewerLoading()
            else {
                ViewerMessage(stringResource(R.string.office_open_error))
                TextButton(onClick = { pick.launch(OfficeFormat.PICKER_TYPES) }) {
                    Text(stringResource(R.string.office_choose_again))
                }
            }
        }
        return
    }

    val name = document.node.name
    val actions: @Composable () -> Unit = {
        if (request.uri.scheme == "content") {
            IconButton(onClick = {
                val view = Intent(Intent.ACTION_VIEW)
                    .setDataAndType(request.uri, document.node.mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val chooser = Intent.createChooser(
                    view,
                    openElsewhere,
                ).putExtra(
                    Intent.EXTRA_EXCLUDE_COMPONENTS,
                    arrayOf(ComponentName(context, MainActivity::class.java)),
                )
                runCatching { context.startActivity(chooser) }.onFailure {
                    Toast.makeText(context, R.string.office_open_error, Toast.LENGTH_SHORT).show()
                }
            }) {
                Icon(
                    Icons.AutoMirrored.Outlined.OpenInNew,
                    openElsewhere,
                )
            }
        }
    }
    val file = document.file
    val initial = remember(document) {
        document.format?.let { office.lastLocation(request.uri, it) } ?: OfficeLocation()
    }
    var registered by remember(document) { mutableStateOf(false) }
    val positioned: (OfficeLocation) -> Unit = { location ->
        document.format?.let { format ->
            if (!registered) {
                office.remember(request.uri, name, format)
                registered = true
            }
            office.saveLocation(request.uri, format, location)
        }
    }
    when {
        file != null -> when (document.format) {
            OfficeFormat.PDF -> PdfViewer(file, name, onBack, actions, initial, positioned)
            OfficeFormat.DOCX -> DocxScreen(file, name, onBack, actions, initial, positioned)
            OfficeFormat.XLSX -> XlsxScreen(file, name, onBack, actions, initial, positioned)
            OfficeFormat.PPTX -> PptxScreen(file, name, onBack, actions, initial, positioned)
            else -> Unit
        }
        document.format == OfficeFormat.CSV || document.format == OfficeFormat.TSV ->
            OfficeEditor(office, request.uri, document.node, document.format, onBack, actions)
        document.format == OfficeFormat.TEXT ->
            OfficeEditor(office, request.uri, document.node, OfficeFormat.TEXT, onBack, actions)
        else -> OfficeViewer(name, onBack) {
            ViewerMessage(stringResource(R.string.office_unsupported))
        }
    }
}

@Composable
internal fun OfficeViewer(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    GlassScreen(title, collapsed = true, onBack = onBack, actions = { actions() }) { modifier ->
        Column(modifier.padding(top = status + NgSpace.xxl + NgSpace.xl).navigationBarsPadding()) {
            content()
        }
    }
}

@Composable
internal fun ViewerLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = NgColors.TextSecondary)
    }
}

@Composable
internal fun ViewerMessage(message: String) {
    Text(message, Modifier.padding(NgSpace.screenH), color = NgColors.TextSecondary)
}

@Composable
private fun <T> ParsedViewer(
    file: File,
    name: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    parse: (OoxmlPackage) -> T,
    content: @Composable (T) -> Unit,
) {
    val result by produceState<Result<T>?>(null, file) {
        value = withContext(Dispatchers.IO) { officeResult { OoxmlPackage(file).use(parse) } }
    }
    OfficeViewer(name, onBack, actions) {
        val parsed = result
        when {
            parsed == null -> ViewerLoading()
            parsed.isFailure -> ViewerMessage(
                stringResource(
                    if (parsed.exceptionOrNull() is ZipException) R.string.office_invalid_ooxml
                    else R.string.office_open_error,
                ),
            )
            else -> parsed.getOrNull()?.let { content(it) }
        }
    }
}

@Composable
private fun DocxScreen(
    file: File,
    name: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    initial: OfficeLocation,
    onPosition: (OfficeLocation) -> Unit,
) = ParsedViewer(file, name, onBack, actions, Docx::parse) { doc ->
    if (doc.blocks.isEmpty()) ViewerMessage(stringResource(R.string.office_empty_doc))
    val numbers = remember(doc) {
        val counters = IntArray(10)
        doc.blocks.map { block ->
            val list = (block as? DocBlock.Paragraph)?.list
            if (list == null) {
                counters.fill(0)
                0
            } else {
                val level = list.level.coerceIn(counters.indices)
                counters.fill(0, level + 1)
                ++counters[level]
            }
        }
    }
    val list = rememberLazyListState(initial.validIndex(doc.blocks.size))
    TrackOfficeList(list, onPosition)
    SelectionContainer {
        LazyColumn(state = list, contentPadding = PaddingValues(NgSpace.screenH)) {
            itemsIndexed(doc.blocks) { index, block -> DocBlockView(block, numbers[index]) }
        }
    }
}

@Composable
private fun DocBlockView(block: DocBlock, number: Int) {
    when (block) {
        is DocBlock.Paragraph -> {
            val type = MaterialTheme.typography
            val style = when (block.heading) {
                1 -> type.headlineSmall
                2 -> type.titleLarge
                3 -> type.titleMedium
                in 4..6 -> type.titleSmall
                else -> type.bodyLarge
            }
            val text = buildAnnotatedString {
                block.runs.forEach { run ->
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold.takeIf { run.bold },
                            fontStyle = FontStyle.Italic.takeIf { run.italic },
                        ),
                    ) { append(run.text) }
                }
            }
            val list = block.list
            if (list == null) {
                Text(text, Modifier.padding(top = NgSpace.s), style = style)
            } else {
                val marker = when {
                    list.ordered -> stringResource(R.string.office_list_number, number)
                    list.level % 2 == 0 -> "•"
                    else -> "◦"
                }
                Row(Modifier.padding(start = NgSpace.l * list.level.coerceIn(0, 9))) {
                    Text(marker, Modifier.width(NgSpace.xl), color = NgColors.TextSecondary)
                    Text(text, style = style)
                }
            }
        }
        is DocBlock.Table -> Column(
            Modifier.padding(vertical = NgSpace.s).horizontalScroll(rememberScrollState()),
        ) {
            block.rows.forEachIndexed { index, row ->
                val background = if (index == 0) NgColors.SurfaceHigh else NgColors.Surface
                Row(Modifier.background(background)) {
                    row.forEach { cell ->
                        Text(
                            cell,
                            Modifier.width(NgSpace.screenH * 7)
                                .border(NgGlass.border, NgColors.Divider).padding(NgSpace.s),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun XlsxScreen(
    file: File,
    name: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    initial: OfficeLocation,
    onPosition: (OfficeLocation) -> Unit,
) = ParsedViewer(file, name, onBack, actions, Xlsx::parse) { workbook ->
    val sheets = workbook.sheets
    val restoredSheet = initial.sheetIndex(sheets.map { it.name })
    var selected by rememberSaveable { mutableIntStateOf(restoredSheet) }
    if (sheets.isEmpty()) {
        ViewerMessage(stringResource(R.string.office_no_sheets))
    } else {
        if (sheets.size > 1) Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(NgSpace.m),
            horizontalArrangement = Arrangement.spacedBy(NgSpace.s),
        ) {
            sheets.forEachIndexed { index, sheet ->
                GlassPill(sheet.name, selected = selected == index, onClick = { selected = index })
            }
        }
        val sheet = sheets[selected.coerceIn(sheets.indices)]
        if (sheet.truncated) ViewerMessage(
            stringResource(R.string.office_sheet_limit, Xlsx.MAX_ROWS, Xlsx.MAX_COLS),
        )
        if (sheet.rows.isEmpty()) ViewerMessage(stringResource(R.string.office_empty_sheet))
        else key(selected) {
            val density = LocalDensity.current
            val sameSheet = selected == restoredSheet &&
                (initial.sheet == null || initial.sheet == sheet.name)
            val initialRow = if (sameSheet) initial.rowIndex(sheet.rows.size) else 0
            val initialX = if (sameSheet) initial.xDp else 0
            val horizontal = rememberScrollState(with(density) { initialX.dp.roundToPx() })
            val vertical = rememberLazyListState(initialRow)
            val report by rememberUpdatedState(onPosition)
            LaunchedEffect(horizontal, vertical, sheet.name, density) {
                snapshotFlow {
                    if (horizontal.isScrollInProgress || vertical.isScrollInProgress ||
                        vertical.layoutInfo.totalItemsCount == 0
                    ) null
                    else OfficeLocation(
                        index = selected, sheet = sheet.name, row = vertical.firstVisibleItemIndex,
                        xDp = with(density) { horizontal.value.toDp().value.toInt() },
                    )
                }.collect { it?.let(report) }
            }
            ReadOnlyTableGrid(sheet.rows, sheet.columns, horizontal, vertical)
        }
    }
}

internal fun columnName(index: Int): String = buildString {
    var remaining = index + 1
    while (remaining > 0) {
        val digit = (remaining - 1) % 26
        append('A' + digit)
        remaining = (remaining - 1) / 26
    }
    reverse()
}

@Composable
internal fun TableGrid(
    rows: List<List<String>>,
    columns: Int,
    onCellClick: ((Int, Int) -> Unit)? = null,
    onRowLongClick: ((Int) -> Unit)? = null,
) {
    val cellWidth = NgSpace.screenH * 6
    val numberWidth = NgSpace.xxl + NgSpace.m
    Box(Modifier.fillMaxSize().horizontalScroll(rememberScrollState())) {
        LazyColumn(
            Modifier.width(numberWidth + cellWidth * columns.coerceAtLeast(1)),
            contentPadding = PaddingValues(bottom = NgSpace.xxl),
        ) {
            item {
                Row(Modifier.background(NgColors.SurfaceHigh)) {
                    Spacer(Modifier.width(numberWidth))
                    repeat(columns) { column ->
                        Text(
                            columnName(column),
                            Modifier.width(cellWidth).padding(NgSpace.s),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
            itemsIndexed(rows) { rowIndex, row ->
                val rowAction = onRowLongClick?.let { action -> { action(rowIndex) } }
                Row(Modifier.heightIn(min = NgSpace.xxl + NgSpace.xs)) {
                    Text(
                        (rowIndex + 1).toString(),
                        Modifier.width(numberWidth).background(NgColors.SurfaceHigh)
                            .then(
                                if (rowAction == null) Modifier else Modifier.combinedClickable(
                                    onClick = rowAction,
                                    onLongClick = rowAction,
                                ),
                            ).padding(vertical = NgSpace.s),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = NgColors.TextSecondary,
                    )
                    repeat(columns) { column ->
                        val text = row.getOrNull(column).orEmpty()
                        val click = if (onCellClick == null) Modifier
                        else Modifier.combinedClickable(
                            onClick = { onCellClick(rowIndex, column) },
                            onLongClick = rowAction,
                        )
                        Text(
                            text,
                            Modifier.width(cellWidth).border(NgGlass.border, NgColors.Divider)
                                .then(click).padding(NgSpace.s),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = if (text.toDoubleOrNull() == null) null else TextAlign.End,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PptxScreen(
    file: File,
    name: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    initial: OfficeLocation,
    onPosition: (OfficeLocation) -> Unit,
) = ParsedViewer(file, name, onBack, actions, Pptx::parse) { presentation ->
    val slides = presentation.slides
    if (slides.isEmpty()) ViewerMessage(stringResource(R.string.office_no_slides))
    val list = rememberLazyListState(initial.validIndex(slides.size))
    val scope = rememberCoroutineScope()
    var choosingSlide by rememberSaveable { mutableStateOf(false) }
    if (slides.size > 1) {
        TextButton(onClick = { choosingSlide = true }) {
            Text(stringResource(R.string.office_choose_slide))
        }
    }
    if (choosingSlide) AlertDialog(
        onDismissRequest = { choosingSlide = false },
        title = { Text(stringResource(R.string.office_choose_slide)) },
        text = {
            LazyColumn(Modifier.heightIn(max = NgSpace.xxl * 10)) {
                itemsIndexed(slides) { index, slide ->
                    TextButton(onClick = {
                        choosingSlide = false
                        scope.launch { list.scrollToItem(index) }
                    }) {
                        Text(stringResource(R.string.office_recent_slide, slide.index))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { choosingSlide = false }) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
    TrackOfficeList(list, onPosition)
    LazyColumn(state = list, contentPadding = PaddingValues(bottom = NgSpace.xxl)) {
        items(slides, key = { it.index }) { slide ->
            val title = stringResource(R.string.office_slide_number, slide.index, slides.size)
            SectionCard(title = title) {
                Column(
                    Modifier.fillMaxWidth().padding(NgSpace.l),
                    verticalArrangement = Arrangement.spacedBy(NgSpace.s),
                ) {
                    slide.title?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(NgSpace.xs)) {
                            slide.paragraphs.forEach { Text(it) }
                        }
                    }
                    slide.images.forEach { path -> SlideImage(file, path) }
                    slide.notes?.let {
                        Text(
                            stringResource(R.string.office_slide_notes, it),
                            color = NgColors.TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackOfficeList(list: LazyListState, onPosition: (OfficeLocation) -> Unit) {
    val report by rememberUpdatedState(onPosition)
    LaunchedEffect(list) {
        snapshotFlow {
            val info = list.layoutInfo
            if (list.isScrollInProgress || info.totalItemsCount == 0) null
            else {
                // A thin sliver of the preceding slide shouldn't become the resume point.
                val prominent = info.visibleItemsInfo.maxByOrNull { item ->
                    (minOf(info.viewportEndOffset, item.offset + item.size) -
                        maxOf(info.viewportStartOffset, item.offset)).coerceAtLeast(0)
                }?.index ?: list.firstVisibleItemIndex
                OfficeLocation(index = prominent)
            }
        }.collect { it?.let(report) }
    }
}

@Composable
private fun SlideImage(file: File, path: String) {
    val bitmap by produceState<Bitmap?>(null, file, path) {
        value = withContext(Dispatchers.IO) {
            officeResult {
                val bytes = OoxmlPackage(file).use { it.bytes(path) } ?: return@officeResult null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            }.getOrNull()
        }
    }
    bitmap?.let {
        Image(
            it.asImageBitmap(),
            null,
            Modifier.fillMaxWidth().heightIn(max = NgSpace.xl * 15)
                .background(NgColors.SurfaceHigh, NgRadius.Small),
            contentScale = ContentScale.Fit,
        )
    }
}
