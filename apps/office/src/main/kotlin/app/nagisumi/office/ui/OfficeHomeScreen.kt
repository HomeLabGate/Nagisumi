// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.nagisumi.core.design.components.GlassIconButton
import app.nagisumi.core.design.components.GlassScreen
import app.nagisumi.core.design.components.LargeTitle
import app.nagisumi.core.design.components.LocalHazeState
import app.nagisumi.core.design.components.SectionCard
import app.nagisumi.core.design.components.SettingsRow
import app.nagisumi.core.design.components.collapsedState
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.office.OfficeFormat
import app.nagisumi.office.OfficeIo
import app.nagisumi.office.OfficeOpenRequest
import app.nagisumi.office.R
import kotlinx.coroutines.launch

private val OfficeButtonSize = NgSpace.xxl + NgSpace.s

@Composable
internal fun OfficeHomeScreen(
    office: OfficeIo,
    onOpen: (OfficeOpenRequest) -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recent by office.recent.collectAsStateWithLifecycle()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onOpen(OfficeOpenRequest(it, null, true)) }
    }
    val create = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) scope.launch {
            if (office.writeTo(uri, "A,B,C\n,,\n,,\n")) {
                onOpen(OfficeOpenRequest(uri, "text/csv", true))
            } else {
                Toast.makeText(context, R.string.office_save_error, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val title = stringResource(R.string.office_title)
    val listState = rememberLazyListState()
    val collapsed by listState.collapsedState()

    GlassScreen(
        title = title,
        collapsed = collapsed,
        actions = {
            GlassIconButton(
                icon = Icons.Outlined.Info,
                contentDescription = stringResource(R.string.about_title),
                onClick = onAbout,
                size = OfficeButtonSize,
                hazeState = LocalHazeState.current,
            )
        },
    ) { contentModifier ->
        LazyColumn(
            modifier = contentModifier,
            state = listState,
            contentPadding = PaddingValues(
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    NgSpace.xxl,
            ),
        ) {
            item {
                LargeTitle(
                    title = title,
                    subtitle = stringResource(R.string.office_subtitle),
                )
            }
            item {
                SectionCard {
                    SettingsRow(
                        title = stringResource(R.string.office_open_file),
                        icon = Icons.Outlined.FolderOpen,
                        subtitle = stringResource(R.string.office_view_formats),
                        onClick = { pick.launch(OfficeFormat.PICKER_TYPES) },
                    )
                    val filename = stringResource(R.string.office_csv_filename)
                    SettingsRow(
                        title = stringResource(R.string.office_new_csv),
                        icon = Icons.Outlined.Add,
                        onClick = { create.launch(filename) },
                    )
                }
            }
            item {
                SectionCard(title = stringResource(R.string.office_recent)) {
                    if (recent.isEmpty()) {
                        SettingsRow(title = stringResource(R.string.office_no_recent))
                    }
                    recent.forEach { document ->
                        SettingsRow(
                            title = document.name,
                            subtitle = DateUtils.getRelativeTimeSpanString(document.opened)
                                .toString(),
                            onClick = {
                                onOpen(OfficeOpenRequest(Uri.parse(document.uri), null, true))
                            },
                        )
                    }
                }
            }
        }
    }
}
