// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.media.core.FolderFilter
import app.nagisumi.feed.R
import kotlinx.coroutines.flow.map

/** Shows indexed video sources and their subfolders in the Saved feed. */
@Composable
internal fun SavedFolderChooser(model: FeedModel, selected: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val sources by model.sources.collectAsStateWithLifecycle(emptyList())
    val filter = FolderFilter.decode(selected)
    val all = stringResource(R.string.feed_all_folders)
    val label = when {
        filter == null -> all
        filter.path.isNotEmpty() -> filter.path.substringAfterLast('/')
        else -> sources.firstOrNull { it.id == filter.sourceId }?.displayName
            ?: stringResource(R.string.feed_folder)
    }
    val haptics = rememberHaptics()
    Box {
        GlassPill(
            label,
            selected = false,
            icon = if (filter == null) Icons.Outlined.FolderCopy else Icons.Outlined.Folder,
            onClick = { haptics.tick(); expanded = true },
        )
        DropdownMenu(
            expanded,
            { expanded = false },
            modifier = Modifier.heightIn(max = NgSpace.xxl * 14).widthIn(min = NgSpace.xxl * 7),
            shape = NgRadius.Card,
            containerColor = NgColors.SurfaceHigh,
        ) {
            fun select(value: String) {
                haptics.tick()
                expanded = false
                model.update { model.preferences.setSavedFolder(value) }
            }

            FolderItem(all, selected.isEmpty(), Icons.Outlined.FolderCopy, 0) { select("") }
            if (expanded) {
                val folders by remember(model) {
                    model.library.videosByDate(newestFirst = true, showHidden = false).map { list ->
                        list.groupBy({ it.sourceId }, { it.relativePath }).mapValues { (_, paths) ->
                            FolderFilter.subfolders(paths.toSet())
                        }
                    }
                }.collectAsStateWithLifecycle(emptyMap())
                sources.filter { it.videoCount > 0 }.forEach { source ->
                    val root = FolderFilter(source.id).encode()
                    HorizontalDivider(color = NgColors.Divider)
                    FolderItem(source.displayName, root == selected, Icons.Outlined.Folder, 0) {
                        select(root)
                    }
                    folders[source.id].orEmpty().forEach { path ->
                        val child = FolderFilter(source.id, path).encode()
                        FolderItem(
                            path.substringAfterLast('/'),
                            child == selected,
                            Icons.Outlined.Folder,
                            1 + path.count { it == '/' },
                        ) { select(child) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderItem(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    depth: Int,
    onSelect: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = {
            Icon(icon, null, Modifier.padding(start = NgSpace.m * depth.coerceAtMost(6)))
        },
        trailingIcon = if (selected) ({ Icon(Icons.Outlined.Check, null) }) else null,
        onClick = onSelect,
    )
}
