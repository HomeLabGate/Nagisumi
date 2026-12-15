// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.player.fullplayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import app.nagisumi.core.design.components.GlassSheet
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.player.R
import app.nagisumi.player.ui.SheetTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class BookmarkEdit(
    val mark: VideoBookmark? = null,
    val position: Long? = null,
    val remove: Boolean = false,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VideoBookmarkSheet(
    activity: FullPlayerActivity,
    engine: VlcEngine,
    ticket: VlcEngine.BookmarkTicket,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var key by remember(ticket) { mutableStateOf<String?>(null) }
    var marks by remember(ticket) { mutableStateOf<List<VideoBookmark>>(emptyList()) }
    var busy by remember(ticket) { mutableStateOf(true) }
    var error by remember(ticket) { mutableStateOf<Int?>(null) }
    var edit by remember(ticket) { mutableStateOf<BookmarkEdit?>(null) }

    fun available() = !activity.controlsLocked && !activity.inPip &&
        activity.requestError == null && engine.acceptsBookmark(ticket)

    LaunchedEffect(ticket, activity.controlsLocked, activity.inPip, engine.bookmarkTicket) {
        if (activity.controlsLocked || activity.inPip || engine.bookmarkTicket != ticket)
            onDismiss()
    }
    LaunchedEffect(ticket) {
        val result = withContext(Dispatchers.IO) {
            bookmarkIo { ticket.source.key(context)?.let { it to engine.bookmarks.read(it) } }
        }
        if (result == null || !available()) error = R.string.player_bookmark_unavailable
        else {
            key = result.first
            marks = result.second
        }
        busy = false
    }

    fun verified(block: suspend (String) -> Unit) {
        val expected = key ?: return
        if (busy || !available()) return
        busy = true
        error = null
        scope.launch {
            try {
                val current = withContext(Dispatchers.IO) { bookmarkIo { ticket.source.key(context) } }
                if (current != expected || !available()) {
                    key = null
                    error = R.string.player_bookmark_unavailable
                    return@launch
                }
                block(expected)
            } finally {
                busy = false
            }
        }
    }

    // Keep the sheet height stable while hashing; otherwise its actions can move below
    // the viewport on a small screen when the list replaces the loading state.
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val sheetHeight = with(LocalDensity.current) { windowHeight.toDp() * 0.66f }
    GlassSheet(onDismiss) { close ->
        LazyColumn(Modifier.fillMaxWidth().height(sheetHeight.coerceAtLeast(120.dp))) {
            item {
                SheetTitle(stringResource(R.string.player_bookmarks))
                Text(stringResource(R.string.player_bookmark_intro), color = NgColors.TextSecondary)
                error?.let { Text(stringResource(it), color = NgColors.TextSecondary) }
                if (busy) CircularProgressIndicator()
                if (key != null) {
                    TextButton(
                        enabled = !busy && marks.size < 100 && available(),
                        onClick = { edit = BookmarkEdit(position = engine.timeMs) },
                    ) { Text(stringResource(R.string.player_bookmark_add)) }
                    if (marks.isEmpty() && !busy) Text(stringResource(R.string.player_bookmark_empty))
                }
            }
            if (key != null) items(marks, key = { it.id }) { mark ->
                Column {
                    Text(mark.name)
                    Text(PlayerMath.formatTime(mark.atMs), color = NgColors.TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(NgSpace.xs)) {
                        TextButton(
                            enabled = !busy && available() &&
                                bookmarkSeekPosition(mark, engine.lengthMs) != null,
                            onClick = {
                                verified {
                                    val position = bookmarkSeekPosition(mark, engine.lengthMs)
                                        ?: return@verified
                                    val a = engine.ab.a
                                    val b = engine.ab.b
                                    if (engine.ab.active && a != null && b != null &&
                                        (position < a || position >= b)
                                    ) {
                                        error = R.string.player_bookmark_repeat
                                    } else {
                                        engine.seekTo(position)
                                        close()
                                    }
                                }
                            },
                        ) { Text(stringResource(R.string.player_bookmark_jump)) }
                        TextButton(
                            enabled = !busy,
                            onClick = { edit = BookmarkEdit(mark = mark) },
                        ) { Text(stringResource(R.string.player_bookmark_rename)) }
                        TextButton(
                            enabled = !busy,
                            onClick = { edit = BookmarkEdit(mark = mark, remove = true) },
                        ) { Text(stringResource(R.string.player_bookmark_remove)) }
                    }
                }
            }
        }
    }

    edit?.let { intent ->
        val prompt = when {
            intent.remove -> R.string.player_bookmark_remove_question
            intent.mark != null -> R.string.player_bookmark_rename
            else -> R.string.player_bookmark_add
        }
        var name by remember(intent) { mutableStateOf(intent.mark?.name.orEmpty()) }
        val time = intent.position ?: intent.mark?.atMs
        val valid = intent.remove || name.trim().isNotEmpty()
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(stringResource(prompt)) },
            text = {
                if (intent.remove) Text(intent.mark?.name.orEmpty())
                else OutlinedTextField(
                    value = name, onValueChange = { name = it.take(80) }, singleLine = true,
                    label = { Text(stringResource(R.string.player_bookmark_name)) },
                    supportingText = { time?.let { Text(PlayerMath.formatTime(it)) } },
                )
            },
            confirmButton = {
                TextButton(enabled = valid && !busy, onClick = {
                    edit = null
                    verified { fingerprint ->
                        val label = if (intent.remove) null else name.trim()
                        val at = intent.position?.takeIf { it in 0 until engine.lengthMs }
                        if (intent.mark == null && at == null) {
                            error = R.string.player_bookmark_unavailable
                        } else {
                            val result = withContext(Dispatchers.IO) {
                                bookmarkIo {
                                    engine.bookmarks.change(fingerprint, intent.mark?.id, label, at)
                                }
                            }
                            if (result != null) marks = result
                            else error = R.string.player_bookmark_save_error
                        }
                    }
                }) {
                    Text(stringResource(if (intent.remove) R.string.player_bookmark_remove
                    else R.string.player_bookmark_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { edit = null }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}
