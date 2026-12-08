// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office

import android.content.Context
import app.nagisumi.core.crash.CrashLogStore
import app.nagisumi.core.files.FileRepository
import app.nagisumi.core.servers.accounts.AccountStore
import app.nagisumi.core.servers.accounts.CredentialStore
import app.nagisumi.core.servers.remote.fs.RemoteStorage
import java.io.File

/** Process-wide dependencies, constructed manually by [OfficeApp]. */
class AppContainer(context: Context) {
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))

    private val credentials = CredentialStore(context)
    private val accounts = AccountStore(context, credentials)
    private val remoteStorage = RemoteStorage(accounts)
    private val files = FileRepository(context, remoteStorage)

    val office = OfficeIo(context, files)
}
