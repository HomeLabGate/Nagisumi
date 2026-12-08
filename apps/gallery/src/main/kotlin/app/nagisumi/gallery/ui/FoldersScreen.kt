// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.EmptyState
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.components.rememberHaptics
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.gallery.R

@Composable
internal fun FoldersScreen(model: GalleryModel, onBack: () -> Unit) {
    val haptics = rememberHaptics()
    val sources by model.sources.collectAsStateWithLifecycle(emptyList())
    val scan by model.scanState.collectAsStateWithLifecycle()
    val failed by model.failed.collectAsStateWithLifecycle()
    var removing by rememberSaveable { mutableStateOf<Long?>(null) }
    val list = rememberLazyListState()
    val collapsed by list.collapsedState()
    val storage = stringResource(R.string.gallery_internal_storage)
    val title = stringResource(R.string.gallery_folders)
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        if (it != null) {
            haptics.confirm()
            model.addFolder(it, storage)
        }
    }

    GlassScreen(
        title = title,
        collapsed = collapsed,
        onBack = onBack,
        overlay = {
            GlassPill(
                stringResource(R.string.gallery_add_folder),
                selected = true,
                icon = Icons.Outlined.CreateNewFolder,
                onClick = { picker.launch(null) },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .padding(bottom = NgSpace.xl),
            )
        },
    ) { modifier ->
        LazyColumn(
            modifier,
            state = list,
            contentPadding = PaddingValues(
                start = NgSpace.m,
                end = NgSpace.m,
                bottom = bottom + NgSpace.xxl * 3,
            ),
            verticalArrangement = Arrangement.spacedBy(NgSpace.s),
        ) {
            item {
                LargeTitle(
                    title,
                    stringResource(R.string.gallery_folders_intro),
                    horizontalPadding = NgSpace.s,
                )
            }
            if (scan.running) item {
                LinearProgressIndicator(
                    Modifier.padding(NgSpace.s).clip(NgRadius.Pill),
                    color = NgColors.TextPrimary,
                    trackColor = NgColors.GlassFillStrong,
                )
            }
            if (sources.isEmpty()) item {
                EmptyState(
                    Icons.Outlined.FolderOpen,
                    stringResource(R.string.gallery_no_folders),
                    stringResource(R.string.gallery_no_folders_body),
                )
            }
            items(sources, key = { it.id }) { source ->
                SettingsRow(
                    title = source.displayName,
                    subtitle = pluralStringResource(
                        R.plurals.gallery_pictures,
                        source.imageCount,
                        source.imageCount,
                    ),
                    icon = Icons.Outlined.Folder,
                    trailing = {
                        IconButton(onClick = { removing = source.id }) {
                            Icon(
                                Icons.Outlined.Delete,
                                stringResource(R.string.gallery_remove_folder),
                            )
                        }
                    },
                )
            }
        }
    }

    sources.firstOrNull { it.id == removing }?.let { source ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = {
                Text(stringResource(R.string.gallery_remove_question, source.displayName))
            },
            text = { Text(stringResource(R.string.gallery_remove_body)) },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    model.removeFolder(source.id)
                }) {
                    Text(stringResource(R.string.gallery_remove), color = NgColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
    if (failed) AlertDialog(
        onDismissRequest = model::clearError,
        title = { Text(stringResource(R.string.gallery_folder_error)) },
        confirmButton = {
            TextButton(onClick = model::clearError) { Text(stringResource(android.R.string.ok)) }
        },
    )
}
