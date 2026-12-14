// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads both packaged notices away from the Compose caller. */
internal suspend fun loadLicenceAssets(readAsset: (String) -> String): Pair<String, String> =
    withContext(Dispatchers.IO) {
        readAsset("licenses/GPL-3.0.txt") to readAsset("licenses/third-party.md")
    }
