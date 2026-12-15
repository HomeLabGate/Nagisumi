// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** Keep absent identities in the saved order so an inactive profile can return to its slots. */
object SimpleAppOrder {
    fun append(order: List<AppKey>, installed: List<AppKey>): List<AppKey> =
        (order + installed).distinct()

    fun visible(order: List<AppKey>, available: List<AppKey>): List<AppKey> {
        val keys = available.toHashSet()
        return append(order, available).filter(keys::contains)
    }

    fun move(order: List<AppKey>, source: AppKey, index: Int): List<AppKey> {
        if (source !in order || index !in order.indices) return order
        return order.toMutableList().apply {
            remove(source)
            add(index.coerceAtMost(size), source)
        }
    }

    fun moveNear(
        order: List<AppKey>, source: AppKey, target: AppKey, after: Boolean,
    ): List<AppKey> {
        if (source == target || source !in order || target !in order) return order
        val index = order.filterNot { it == source }.indexOf(target)
        return move(order, source, if (after) index + 1 else index)
    }

    /** Apply the draft only to its still-visible keys. Pins and absent/new apps keep their slots. */
    fun merge(
        stored: List<AppKey>, draft: List<AppKey>, available: List<AppKey>,
    ): List<AppKey> {
        val present = available.toHashSet()
        val kept = draft.distinct().filter(present::contains)
        val movedKeys = kept.toHashSet()
        val replacements = kept.iterator()
        return append(stored, available).map { key ->
            if (key in movedKeys) replacements.next() else key
        }
    }
}
