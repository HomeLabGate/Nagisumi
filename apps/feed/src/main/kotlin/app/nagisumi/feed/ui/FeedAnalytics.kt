// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed.ui

import androidx.annotation.OptIn
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.analytics.AnalyticsListener

/** Resolve the event's timeline, never a possibly newer player.currentMediaItem. */
@OptIn(UnstableApi::class)
internal fun AnalyticsListener.EventTime.feedMediaId(): String? =
    if (windowIndex in 0 until timeline.windowCount) {
        timeline.getWindow(windowIndex, Timeline.Window()).mediaItem.mediaId
    } else null
