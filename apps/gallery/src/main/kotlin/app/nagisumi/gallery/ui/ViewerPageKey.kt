// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery.ui

/** A missing media key must never silently select a different image. */
internal fun viewerPageIndex(keys: List<String>, selectedKey: String?): Int? =
    selectedKey?.let { key -> keys.indexOf(key).takeIf { it >= 0 } }
