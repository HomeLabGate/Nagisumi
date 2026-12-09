// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.nagisumi.core.design.components.glass
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgRadius
import app.nagisumi.core.design.theme.NgSpace
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.home.system.GlanceState

/** Next-alarm and battery cards under the clock; each hides when its data is missing. */
@Composable
fun GlanceCards(
    state: GlanceState,
    onAlarmClick: () -> Unit,
    onBatteryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(NgSpace.m)) {
        state.nextAlarm?.let { alarm ->
            GlanceCard(stringResource(R.string.glance_alarm), alarm, onAlarmClick)
        }
        state.battery?.let { battery ->
            val value = stringResource(
                if (battery.charging) R.string.glance_battery_charging else R.string.glance_battery,
                battery.percent,
            )
            GlanceCard(stringResource(R.string.glance_battery_title), value, onBatteryClick)
        }
    }
}

@Composable
private fun GlanceCard(title: String, value: String, onClick: () -> Unit) {
    Column(
        Modifier
            .glass(NgRadius.Card)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title: $value"
                role = Role.Button
            }
            .clickable(onClick = onClick)
            .padding(horizontal = NgSpace.l, vertical = NgSpace.m),
    ) {
        BasicText(
            text = title,
            style = NgType.caption.copy(color = NgColors.TextSecondary),
            maxLines = 1,
        )
        BasicText(
            text = value,
            style = NgType.label.copy(color = NgColors.TextPrimary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
