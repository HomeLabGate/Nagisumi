// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.widgets

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.nagisumi.home.R
import app.nagisumi.launcher.core.WidgetHeightBounds

@Composable
internal fun WidgetResizeDialog(
    id: Int,
    bounds: WidgetHeightBounds,
    savedHeight: Int?,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var height by rememberSaveable(id, bounds.minimum, bounds.maximum) {
        mutableIntStateOf(bounds.clamp(savedHeight))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.widget_resize)) },
        text = {
            androidx.compose.foundation.layout.Column {
                Text(stringResource(R.string.widget_resize_size, height))
                Row {
                    TextButton(
                        enabled = height > bounds.minimum,
                        onClick = { height = bounds.clamp(height - 24) },
                    ) { Text(stringResource(R.string.widget_resize_smaller)) }
                    TextButton(
                        enabled = height < bounds.maximum,
                        onClick = { height = bounds.clamp(height + 24) },
                    ) { Text(stringResource(R.string.widget_resize_larger)) }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
        confirmButton = {
            TextButton(onClick = { onApply(height) }) {
                Text(stringResource(R.string.widget_resize_apply))
            }
        },
    )
}
