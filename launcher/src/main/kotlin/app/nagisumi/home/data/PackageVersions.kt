// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.data

import app.nagisumi.launcher.core.AppKey

internal data class ProfilePackage(val packageName: String, val userId: Long)

internal val AppKey.profilePackage: ProfilePackage
    get() = ProfilePackage(packageName, userId)

/** Resource generation is independent of the ordering or equality of app entries. */
internal data class PackageVersions(
    private val sequence: Long = 0,
    private val epoch: Long = 0,
    private val revisions: Map<ProfilePackage, Long> = emptyMap(),
) {
    fun revision(target: ProfilePackage): Long = revisions[target] ?: epoch

    fun advance(changed: Set<ProfilePackage>): PackageVersions {
        val next = sequence + 1
        // Profile-wide events can add or remove apps without naming affected packages.
        if (changed.isEmpty()) return PackageVersions(next, next)
        return copy(sequence = next, revisions = revisions + changed.associateWith { next })
    }
}

enum class DockAvailability { READY, MISSING, UNAVAILABLE }
