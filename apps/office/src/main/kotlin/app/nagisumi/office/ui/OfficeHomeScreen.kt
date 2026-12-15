// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office.ui

import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
    var query by rememberSaveable { mutableStateOf("") }
    val matches = recent.filter { item ->
        item.name.contains(query.trim(), ignoreCase = true) ||
            item.format?.label?.contains(query.trim(), ignoreCase = true) == true
    }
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
                    if (recent.isNotEmpty()) {
                        OutlinedTextField(
                            query, { query = it },
                            Modifier.fillMaxWidth().padding(horizontal = NgSpace.m),
                            singleLine = true,
                            label = { Text(stringResource(R.string.office_find_recent)) },
                        )
                    }
                    if (recent.isNotEmpty() && matches.isEmpty()) {
                        SettingsRow(title = stringResource(R.string.office_no_recent_matches))
                    }
                    matches.forEach { document ->
                        val position = document.location
                        val place = position?.let {
                            when (document.format) {
                                OfficeFormat.PDF -> stringResource(R.string.office_pdf_page, it.index + 1)
                                OfficeFormat.PPTX -> stringResource(R.string.office_recent_slide, it.index + 1)
                                OfficeFormat.XLSX -> stringResource(R.string.office_recent_sheet,
                                    it.sheet.orEmpty(), it.row + 1)
                                OfficeFormat.DOCX -> stringResource(R.string.office_recent_section, it.index + 1)
                                else -> null
                            }
                        }
                        val detail = listOfNotNull(document.format?.label, place,
                            DateUtils.getRelativeTimeSpanString(document.opened).toString())
                            .joinToString(" · ")
                        SettingsRow(
                            title = document.name,
                            subtitle = detail,
                            onClick = {
                                onOpen(OfficeOpenRequest(Uri.parse(document.uri), null, true))
                            },
                            trailing = {
                                GlassIconButton(
                                    Icons.Outlined.Close,
                                    stringResource(R.string.office_forget_recent, document.name),
                                    onClick = { office.forget(document.uri) },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
