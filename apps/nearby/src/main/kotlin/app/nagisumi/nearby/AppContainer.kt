// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.nearby

import android.content.Context
import app.nagisumi.core.crash.CrashLogStore
import app.nagisumi.core.files.FileRepository
import app.nagisumi.core.servers.accounts.AccountStore
import app.nagisumi.core.servers.accounts.CredentialStore
import app.nagisumi.core.servers.remote.fs.RemoteStorage
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient

/** Manual dependency container, as in the other suite apps. */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))
    private val credentials = CredentialStore(context)
    private val accounts = AccountStore(context, credentials)
    val http = OkHttpClient()
    val files = FileRepository(context, RemoteStorage(accounts))
    val nearby = NearbyManager(context, http, credentials, files, appScope)
}
