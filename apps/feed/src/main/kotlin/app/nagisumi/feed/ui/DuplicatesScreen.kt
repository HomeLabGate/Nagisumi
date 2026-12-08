// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import android.text.format.DateUtils
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.data.db.MediaEntity
import app.nagisumi.feed.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@Composable
internal fun DuplicatesScreen(model: FeedModel, onBack: () -> Unit) {
    val visible = showHiddenItems(model)
    key(visible) { DuplicateResults(model, onBack, visible) }
}

@Composable
private fun DuplicateResults(model: FeedModel, onBack: () -> Unit, showHidden: Boolean) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val state = rememberLazyListState()
    val collapsed by state.collapsedState()
    val title = stringResource(R.string.feed_duplicates)
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        NgSpace.xxl * 3
    var groups by remember { mutableStateOf<List<List<MediaEntity>>?>(null) }
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var running by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val progress = remember { MutableStateFlow(0f) }
    val progressValue by progress.collectAsStateWithLifecycle()
    val targets = groups.orEmpty().flatten().filter { it.id in selected }
    val reclaimable = Formatter.formatFileSize(context, targets.sumOf { it.size })

    fun scan() {
        if (running || deleting) return
        failed = false
        running = true
        progress.value = 0f
        scope.launch {
            try {
                val found = model.duplicates.findDuplicates(showHidden) { done, total ->
                    progress.value = if (total > 0) {
                        (done.toFloat() / total).coerceIn(0f, 1f)
                    } else 1f
                }
                groups = found
                // Select the later copies and keep the oldest by default.
                selected = found.flatMap { it.drop(1) }.map { it.id }.toSet()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally {
                running = false
            }
        }
    }

    GlassScreen(
        title,
        collapsed,
        onBack = onBack,
        overlay = {
            if (targets.isNotEmpty() && !running && !deleting) GlassPill(
                stringResource(R.string.feed_trash_selected, targets.size, reclaimable),
                selected = true,
                onClick = { confirm = true },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .padding(bottom = NgSpace.xl),
                icon = Icons.Outlined.Delete,
            )
        },
    ) { modifier ->
        LazyColumn(
            modifier,
            state = state,
            contentPadding = PaddingValues(start = NgSpace.m, end = NgSpace.m, bottom = bottom),
            verticalArrangement = Arrangement.spacedBy(NgSpace.m),
        ) {
            item {
                LargeTitle(
                    title,
                    stringResource(R.string.feed_duplicates_body),
                    horizontalPadding = NgSpace.s,
                )
            }
            if (!running && !deleting) item {
                GlassPill(
                    stringResource(
                        if (groups == null) R.string.feed_scan_library else R.string.feed_rescan,
                    ),
                    selected = groups == null,
                    onClick = ::scan,
                    icon = Icons.Outlined.Search,
                )
            }
            if (running) item {
                LinearProgressIndicator(
                    progress = { progressValue },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (deleting) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (failed) item {
                Text(stringResource(R.string.feed_duplicate_scan_error), color = NgColors.Danger)
            }
            if (groups?.isEmpty() == true && !running) item {
                EmptyState(
                    Icons.Outlined.ContentCopy,
                    stringResource(R.string.feed_no_duplicates),
                    stringResource(R.string.feed_no_duplicates_body),
                )
            }
            items(groups.orEmpty(), key = { it.first().id }) { group ->
                Column(
                    Modifier.fillMaxWidth().clip(NgRadius.Large).background(NgColors.Surface)
                        .padding(NgSpace.m),
                    verticalArrangement = Arrangement.spacedBy(NgSpace.s),
                ) {
                    val size = Formatter.formatFileSize(context, group.first().size)
                    Text(
                        pluralStringResource(
                            R.plurals.feed_copy_count,
                            group.size,
                            group.size,
                            size,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    group.forEachIndexed { index, item ->
                        val checked = item.id in selected
                        DuplicateRow(item, index == 0, checked, enabled = !running && !deleting) {
                            haptics.tick()
                            selected = if (it) selected + item.id else selected - item.id
                        }
                    }
                }
            }
        }
    }

    if (confirm) {
        val removesEveryCopy = groups.orEmpty().any { group -> group.all { it.id in selected } }
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = {
                Text(pluralStringResource(R.plurals.feed_trash_count, targets.size, targets.size))
            },
            text = {
                Text(
                    stringResource(
                        if (removesEveryCopy) R.string.feed_trash_every_copy
                        else R.string.feed_trash_help,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    deleting = true
                    scope.launch {
                        try {
                            val moved = mutableSetOf<Long>()
                            targets.forEach { item ->
                                if (moveToTrash(model, item)) moved += item.id
                            }
                            groups = groups.orEmpty().map { group ->
                                group.filterNot { it.id in moved }
                            }.filter { it.size > 1 }
                            selected -= moved
                            if (moved.size < targets.size) Toast.makeText(
                                context,
                                R.string.feed_trash_error,
                                Toast.LENGTH_SHORT,
                            ).show()
                            else haptics.confirm()
                        } finally {
                            deleting = false
                        }
                    }
                }) { Text(stringResource(R.string.feed_move_to_trash), color = NgColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

private suspend fun moveToTrash(model: FeedModel, item: MediaEntity): Boolean = try {
    model.library.deleteFile(item)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    false
}

@Composable
private fun DuplicateRow(
    item: MediaEntity,
    oldest: Boolean,
    checked: Boolean,
    enabled: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    val date = DateUtils.getRelativeTimeSpanString(item.dateModified).toString()
    val description = if (oldest) stringResource(R.string.feed_oldest_copy, date) else date
    Row(
        Modifier.fillMaxWidth().clip(NgRadius.Small)
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChecked)
            .padding(vertical = NgSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NgSpace.m),
    ) {
        MediaThumbnail(
            item,
            Modifier.size(NgSpace.xxl + NgSpace.l, NgSpace.xxl * 2).clip(NgRadius.Small),
        )
        Column(Modifier.weight(1f)) {
            Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(item.relativePath.ifBlank { null }, description).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = NgColors.TextSecondary,
            )
        }
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
    }
}
