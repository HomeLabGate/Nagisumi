// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import java.text.Collator
import java.util.Locale

/** Locale-aware A-Z ordering that is independent of repository emission order. */
object AppOrdering {
    fun sort(apps: List<AppEntry>, locale: Locale): List<AppEntry> =
        apps.sortedWith(comparator(locale))

    internal fun comparator(locale: Locale): Comparator<AppEntry> {
        val collator = Collator.getInstance(locale).apply {
            strength = Collator.SECONDARY
        }
        val labels = Comparator<AppEntry> { left, right ->
            collator.compare(left.label.trim(), right.label.trim())
        }
        return labels
            .thenBy { it.packageName }
            .thenBy { it.activityName }
            .thenBy { it.userId }
    }
}
