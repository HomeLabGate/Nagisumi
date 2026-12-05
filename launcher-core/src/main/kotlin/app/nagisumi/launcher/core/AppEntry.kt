// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

/** Launcher-visible activity with the display fields needed by ordering and search. */
data class AppEntry(
    val key: AppKey,
    val label: String,
    val packageName: String,
    val activityName: String,
    val userId: Long,
    val isWorkProfile: Boolean,
)
