// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.launcher.core.DockAssignment

@Composable
internal fun DockAssignmentDialog(
    assignment: DockAssignment,
    appLabel: String,
    displacedLabel: String?,
    writing: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val source = assignment.source
    val to = assignment.destination + 1
    val moving = source != null
    AlertDialog(
        modifier = Modifier.widthIn(max = 320.dp),
        onDismissRequest = { if (!writing) onCancel() },
        title = {
            Text(
                if (source != null) stringResource(R.string.dock_move_title, source + 1, to)
                else stringResource(R.string.dock_replace_title, to),
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(NgSpace.s),
            ) {
                Text(
                    stringResource(R.string.dock_place_app, appLabel, to),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (source != null) Text(stringResource(R.string.dock_slot_emptied, source + 1))
                if (displacedLabel != null) {
                    Text(
                        stringResource(R.string.dock_pin_removed, displacedLabel),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !writing, onClick = onConfirm) {
                val action = if (moving) R.string.dock_move_now else R.string.dock_replace_now
                Text(stringResource(action))
            }
        },
        dismissButton = {
            TextButton(enabled = !writing, onClick = onCancel) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
