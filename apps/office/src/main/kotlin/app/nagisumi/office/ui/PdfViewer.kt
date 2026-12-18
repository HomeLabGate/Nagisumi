// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.office.R
import app.nagisumi.office.OfficeLocation
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Serializes access to PdfRenderer and caches rendered pages. */
private class PdfDoc(file: File) {
    private val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = try {
        PdfRenderer(fd)
    } catch (failure: Throwable) {
        fd.close()
        throw failure
    }
    private val lock = Mutex()
    private var closed = false
    val pageCount: Int = renderer.pageCount
    private val cache = object : LruCache<Int, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
    }

    data class Match(val page: Int, val rects: List<RectF>) // rects normalized to 0..1

    suspend fun render(index: Int, widthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        cache.get(index)?.takeIf { it.width >= widthPx * 0.9 }?.let { return@withContext it }
        lock.withLock {
            if (closed) return@withLock null
            renderer.openPage(index).use { page ->
                val w = widthPx.coerceIn(200, 2400)
                val h = (w.toFloat() * page.height / page.width).toInt().coerceIn(1, 4000)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                cache.put(index, bmp)
                bmp
            }
        }
    }

    val canSearch: Boolean get() = Build.VERSION.SDK_INT >= 35

    /** Text search uses the Android 15+ PDF text API. */
    suspend fun search(query: String, onProgress: (Int) -> Unit): List<Match> =
        withContext(Dispatchers.IO) { searchPages(query, onProgress) }

    private suspend fun searchPages(query: String, onProgress: (Int) -> Unit): List<Match> {
        if (!canSearch || query.isBlank()) return emptyList()
        val out = ArrayList<Match>()
        for (i in 0 until pageCount) {
            kotlin.coroutines.coroutineContext.ensureActive()
            val m = lock.withLock {
                if (closed) return out
                renderer.openPage(i).use { page -> searchPage(page, query) }
            }
            if (m != null) out.add(m)
            withContext(Dispatchers.Main) { onProgress(i) }
        }
        return out
    }

    @androidx.annotation.RequiresApi(35)
    private fun searchPage(page: PdfRenderer.Page, query: String): Match? {
        val hits = page.searchText(query)
        if (hits.isEmpty()) return null
        val width = page.width.toFloat()
        val height = page.height.toFloat()
        val rects = hits.flatMap { it.bounds }.map {
            RectF(it.left / width, it.top / height, it.right / width, it.bottom / height)
        }
        return Match(page.index, rects)
    }

    suspend fun close() = lock.withLock {
        closed = true
        renderer.close()
        cache.evictAll()
    }
}

@Composable
internal fun PdfViewer(
    file: File,
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    initial: OfficeLocation,
    onPosition: (OfficeLocation) -> Unit,
) {
    val doc by produceState<Result<PdfDoc>?>(null, file) {
        var opened: PdfDoc? = null
        try {
            value = officeResult {
                withContext(Dispatchers.IO) { PdfDoc(file).also { opened = it } }
            }
            awaitCancellation()
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { opened?.close() }
        }
    }
    val result = doc
    val pdf = result?.getOrNull()
    if (pdf != null && pdf.pageCount > 0) {
        PdfPages(pdf, title, onBack, actions, initial, onPosition)
    } else OfficeViewer(title, onBack, actions) {
        when {
            result == null -> ViewerLoading()
            result.exceptionOrNull() is SecurityException ->
                ViewerMessage(stringResource(R.string.office_pdf_protected))
            pdf != null -> ViewerMessage(stringResource(R.string.office_pdf_empty))
            else -> ViewerMessage(stringResource(R.string.office_open_error))
        }
    }
}

@Composable
private fun PdfPages(
    doc: PdfDoc,
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit,
    initial: OfficeLocation,
    onPosition: (OfficeLocation) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = initial.validIndex(doc.pageCount)) { doc.pageCount }
    val record by rememberUpdatedState(onPosition)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { record(OfficeLocation(index = it)) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var jumping by rememberSaveable { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var matches by remember { mutableStateOf<List<PdfDoc.Match>?>(null) }
    var matchIndex by remember { mutableIntStateOf(0) }
    var searchProgress by remember { mutableStateOf<Int?>(null) }
    var chrome by rememberSaveable { mutableStateOf(true) }

    var submitted by rememberSaveable { mutableStateOf("") }
    var searchFailed by remember { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage) {
        scale = 1f
        offset = Offset.Zero
    }
    LaunchedEffect(submitted, searching) {
        matches = null
        matchIndex = 0
        searchFailed = false
        searchProgress = null
        if (!searching || submitted.isBlank()) return@LaunchedEffect
        searchProgress = 0
        val result = officeResult { doc.search(submitted) { searchProgress = it } }
        searchProgress = null
        searchFailed = result.isFailure
        matches = result.getOrNull()
        matches?.firstOrNull()?.let { pager.animateScrollToPage(it.page) }
    }

    val highlight = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewportWidth = maxWidth
        val viewportHeight = maxHeight
        val density = LocalDensity.current
        val widthPx = (with(density) { maxWidth.roundToPx() } * 2).coerceIn(200, 2400)
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = scale <= 1.01f,
            beyondViewportPageCount = 1,
            key = { it },
        ) { index ->
            val rendered by produceState<Result<Bitmap?>?>(null, index, widthPx) {
                value = officeResult { doc.render(index, widthPx) }
            }
            val isCurrent = index == pager.currentPage
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(index) {
                        detectTapGestures(
                            onTap = { chrome = !chrome },
                            onDoubleTap = { p ->
                                if (scale > 1.01f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    offset = (center - p) * (scale - 1f)
                                }
                            },
                        )
                    }
                    .pointerInput(index) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.size > 1 || scale > 1.01f) {
                                    val newScale = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                                    val maxX = size.width * (newScale - 1) / 2f
                                    val maxY = size.height * (newScale - 1) / 2f
                                    val o = offset + event.calculatePan()
                                    scale = newScale
                                    offset = if (newScale <= 1.01f) Offset.Zero else Offset(
                                        o.x.coerceIn(-maxX, maxX),
                                        o.y.coerceIn(-maxY, maxY),
                                    )
                                    event.changes.filter { it.positionChanged() }.forEach {
                                        it.consume()
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val b = rendered?.getOrNull()
                if (rendered == null) CircularProgressIndicator(color = NgColors.TextSecondary)
                else if (b == null) ViewerMessage(stringResource(R.string.office_open_error))
                else {
                    val pageMatches = matches?.firstOrNull { it.page == index }?.rects.orEmpty()
                    Box(
                        Modifier.size(
                            minOf(viewportWidth, viewportHeight * (b.width.toFloat() / b.height)),
                            minOf(viewportHeight, viewportWidth * (b.height.toFloat() / b.width)),
                        )
                            .graphicsLayer {
                                if (isCurrent) {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                            },
                    ) {
                        Image(
                            b.asImageBitmap(),
                            stringResource(R.string.office_pdf_page, index + 1),
                            Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )
                        if (pageMatches.isNotEmpty()) Canvas(Modifier.fillMaxSize()) {
                            pageMatches.forEach { r ->
                                drawRect(
                                    highlight,
                                    Offset(r.left * size.width, r.top * size.height),
                                    Size(r.width() * size.width, r.height() * size.height),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top bar: back, title, page pill (tap to jump), search, extra actions.
        if (chrome) Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = NgSpace.m, vertical = NgSpace.s)
                .chromeGlass(NgRadius.Pill).padding(horizontal = NgSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    stringResource(R.string.office_back),
                    tint = NgColors.TextPrimary,
                )
            }
            Text(
                title,
                Modifier.weight(1f),
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall,
                color = NgColors.TextPrimary,
                overflow = TextOverflow.Ellipsis,
            )
            if (doc.canSearch) IconButton(onClick = { searching = !searching }) {
                Icon(
                    Icons.Outlined.Search,
                    stringResource(R.string.office_search),
                    tint = NgColors.TextPrimary,
                )
            }
            actions()
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars).imePadding().padding(NgSpace.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NgSpace.s),
        ) {
            if (searching) Row(
                Modifier.fillMaxWidth().chromeGlass(NgRadius.Card).padding(horizontal = NgSpace.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.weight(1f).padding(vertical = NgSpace.xs),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.office_pdf_find)) },
                    supportingText = {
                        val m = matches
                        Text(when {
                            searchProgress != null -> stringResource(
                                R.string.office_pdf_searching,
                                (searchProgress ?: 0) + 1,
                                doc.pageCount,
                            )
                            searchFailed -> stringResource(R.string.office_search_error)
                            m == null -> stringResource(R.string.office_pdf_search_help)
                            m.isEmpty() -> stringResource(R.string.office_no_matches)
                            else -> stringResource(
                                R.string.office_pdf_match,
                                m[matchIndex].page + 1,
                                matchIndex + 1,
                                m.size,
                            )
                        })
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitted = query.trim() }),
                )
                val pages = matches.orEmpty()
                fun stepMatch(direction: Int) {
                    if (pages.isEmpty()) return
                    matchIndex = (matchIndex + direction + pages.size) % pages.size
                    val page = pages[matchIndex].page
                    scope.launch { pager.animateScrollToPage(page) }
                }
                IconButton(onClick = { stepMatch(-1) }, enabled = pages.size > 1) {
                    Icon(
                        Icons.Outlined.KeyboardArrowUp,
                        stringResource(R.string.office_prev_match),
                    )
                }
                IconButton(onClick = { stepMatch(1) }, enabled = pages.size > 1) {
                    Icon(
                        Icons.Outlined.KeyboardArrowDown,
                        stringResource(R.string.office_next_match),
                    )
                }
                IconButton(onClick = {
                    searching = false
                    submitted = ""
                    query = ""
                }) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.office_close_search))
                }
            }
            if (chrome || searching) GlassPill(
                stringResource(R.string.office_pdf_position, pager.currentPage + 1, doc.pageCount),
                selected = false,
                onClick = { jumping = true },
            )
        }
    }

    if (jumping) {
        var text by rememberSaveable { mutableStateOf("") }
        val page = text.toIntOrNull()?.takeIf { it in 1..doc.pageCount }
        val go = {
            if (page != null) {
                jumping = false
                scope.launch { pager.scrollToPage(page - 1) }
            }
            Unit
        }
        AlertDialog(
            onDismissRequest = { jumping = false },
            containerColor = NgColors.SurfaceHigh,
            shape = NgRadius.Large,
            title = { Text(stringResource(R.string.office_go_to_page)) },
            text = {
                OutlinedTextField(
                    text,
                    { text = it.filter(Char::isDigit).take(10) },
                    singleLine = true,
                    label = {
                        Text(stringResource(R.string.office_pdf_page_range, doc.pageCount))
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = { go() }),
                )
            },
            confirmButton = {
                TextButton(onClick = go, enabled = page != null) {
                    Text(stringResource(R.string.office_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { jumping = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
