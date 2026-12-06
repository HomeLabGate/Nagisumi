// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.servers.remote.nextcloud

import okhttp3.OkHttpClient

// TODO(task 035): replace these referenced types with the full Nextcloud implementation.
class LoginFlowV2(@Suppress("unused") private val http: OkHttpClient) {
    data class Result(val server: String, val loginName: String, val appPassword: String)

    fun currentUser(baseUrl: String, auth: Map<String, String>): Pair<String, String> =
        notYetPorted()
}

object LoginUrls {
    fun accountAddresses(workingBase: String, reported: String): Pair<String, String?> =
        notYetPorted()
}

object NextcloudPaths {
    fun authHeader(loginName: String, appPassword: String): Map<String, String> = notYetPorted()
}

private fun notYetPorted(): Nothing =
    throw UnsupportedOperationException("Nextcloud support is implemented in task 035")
