// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import java.text.Collator
import java.util.Locale

/** Locale-aware A-Z ordering that is independent of repository emission order. */
object AppOrdering {
    fun sort(apps: List<AppEntry>, locale: Locale): List<AppEntry> =
        apps.sortedWith(comparator(locale))

    /** The drawer and its index must use the same order after a rename. */
    fun visible(
        apps: List<AppEntry>,
        hidden: Set<AppKey>,
        renamed: Map<AppKey, String>,
        locale: Locale,
    ): List<AppEntry> {
        val visible = apps.filterNot { it.key in hidden }
        // The repository already sorted the system labels.
        if (renamed.isEmpty()) return visible
        return sort(visible.map { app ->
            renamed[app.key]?.let { app.copy(label = it) } ?: app
        }, locale)
    }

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
