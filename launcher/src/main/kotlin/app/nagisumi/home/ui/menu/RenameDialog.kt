// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import app.nagisumi.core.design.components.GlassPill
import app.nagisumi.core.design.components.chromeGlass
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R

/**
 * Glass dialog with the current name prefilled. [originalLabel] shows as the hint so the user
 * can see what Reset returns to; saving a blank name also resets.
 */
@Composable
fun RenameDialog(
    currentName: String,
    originalLabel: String,
    onSave: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(currentName) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .chromeGlass(NgRadius.Large)
                .padding(NgSpace.xl),
            verticalArrangement = Arrangement.spacedBy(NgSpace.l),
        ) {
            BasicText(
                text = stringResource(R.string.rename_title),
                style = NgType.title.copy(color = NgColors.TextPrimary),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(NgRadius.Small)
                    .background(NgColors.GlassFill)
                    .padding(NgSpace.l),
            ) {
                if (text.isEmpty()) {
                    BasicText(
                        text = originalLabel,
                        style = NgType.body.copy(color = NgColors.TextTertiary),
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = NgType.body.copy(color = NgColors.TextPrimary),
                    cursorBrush = SolidColor(NgColors.TextPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(NgSpace.s)) {
                GlassPill(stringResource(R.string.rename_cancel), false, onDismiss)
                GlassPill(stringResource(R.string.rename_reset), false, onReset)
                GlassPill(stringResource(R.string.rename_save), true, { onSave(text) })
            }
        }
    }
}
