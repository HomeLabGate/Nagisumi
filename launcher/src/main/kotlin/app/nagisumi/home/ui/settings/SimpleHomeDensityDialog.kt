// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.home.R
import app.nagisumi.launcher.core.SimpleHomeDensity

internal fun SimpleHomeDensity.labelResource(): Int = when (this) {
    SimpleHomeDensity.ROOMY -> R.string.simple_home_density_roomy
    SimpleHomeDensity.BALANCED -> R.string.simple_home_density_balanced
    SimpleHomeDensity.COMPACT -> R.string.simple_home_density_compact
}

@Composable
internal fun SimpleHomeDensityDialog(
    current: SimpleHomeDensity,
    onApply: (SimpleHomeDensity) -> Unit,
    onDismiss: () -> Unit,
) {
    var selection by rememberSaveable(current) { mutableStateOf(current.ordinal) }
    val options = SimpleHomeDensity.entries
    val preview = options[selection]
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.simple_home_density)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(NgSpace.m),
            ) {
                Column(Modifier.selectableGroup()) {
                    options.forEachIndexed { index, density ->
                        val selected = selection == index
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { selection = index },
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NgSpace.m),
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Text(stringResource(density.labelResource()))
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .background(NgColors.Background, NgRadius.Card)
                        .padding(NgSpace.m),
                    verticalArrangement = Arrangement.spacedBy(NgSpace.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    repeat(2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            repeat(preview.sampleColumns) {
                                Box(
                                    Modifier.size(NgSpace.xl)
                                        .background(NgColors.ChromeHighlight, NgRadius.Small),
                                )
                            }
                        }
                    }
                }
                Text(stringResource(R.string.simple_home_density_preview))
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(preview) }) {
                Text(stringResource(R.string.simple_home_density_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}
