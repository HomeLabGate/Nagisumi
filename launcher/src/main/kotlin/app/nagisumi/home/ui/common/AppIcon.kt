// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import java.text.NumberFormat
import app.nagisumi.core.design.theme.NgColors
import app.nagisumi.core.design.theme.NgType
import app.nagisumi.home.R
import app.nagisumi.launcher.core.NotificationBadgeMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagisumi.home.data.IconLoader
import app.nagisumi.launcher.core.AppKey

val AppIconSize = 56.dp

/** Launcher icon loaded off the main thread; empty space until the bitmap arrives. */
@Composable
fun AppIcon(
    key: AppKey,
    loader: IconLoader,
    modifier: Modifier = Modifier,
    size: Dp = AppIconSize,
    badgeCount: Int = 0,
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.OFF,
) {
    val revisions = remember(key, loader) { loader.revisions(key) }
    val revision by revisions.collectAsState(initial = loader.currentRevision(key))
    Box(modifier.size(size)) {
        // Reset the image for a new target or generation rather than showing the old
        // bitmap until the async decode has completed.
        key(key, loader, revision) {
            val bitmap by produceState<ImageBitmap?>(initialValue = null) {
                value = loader.load(key, revision)
            }
            bitmap?.let {
                Image(bitmap = it, contentDescription = null, modifier = Modifier.size(size))
            }
        }
        if (badgeCount > 0 && badgeMode != NotificationBadgeMode.OFF) {
            val description = pluralStringResource(
                R.plurals.badge_active_notifications, badgeCount, badgeCount,
            )
            val badge = Modifier.align(Alignment.TopEnd)
                .background(NgColors.Accent, CircleShape)
                .clearAndSetSemantics { stateDescription = description }
            if (badgeMode == NotificationBadgeMode.DOT) {
                Box(badge.size(10.dp))
            } else {
                val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]
                val count = remember(locale, badgeCount) {
                    NumberFormat.getIntegerInstance(locale ?: java.util.Locale.getDefault())
                        .format(badgeCount.coerceAtMost(99))
                }
                BasicText(
                    if (badgeCount <= 99) count else stringResource(R.string.badge_count_overflow, count),
                    modifier = badge.padding(horizontal = 4.dp, vertical = 1.dp),
                    style = NgType.label.copy(color = NgColors.OnAccent),
                    maxLines = 1,
                )
            }
        }
    }
}
