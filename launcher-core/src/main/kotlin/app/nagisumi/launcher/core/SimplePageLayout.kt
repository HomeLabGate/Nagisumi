// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** A page is an ordered slice of profile-aware app identities. */
data class SimplePageLayout(private val keys: List<AppKey>, val capacity: Int) {
    init { require(capacity > 0) }

    val pageCount: Int get() = if (keys.isEmpty()) 1 else (keys.size - 1) / capacity + 1

    fun keysOn(page: Int): List<AppKey> {
        if (page !in 0 until pageCount) return emptyList()
        val start = page * capacity
        return keys.subList(start, start + minOf(capacity, keys.size - start))
    }

    fun pageFor(anchor: AppKey?, previousPage: Int): Int {
        val index = if (anchor == null) -1 else keys.indexOf(anchor)
        return if (index >= 0) index / capacity else previousPage.coerceIn(0, pageCount - 1)
    }
}
