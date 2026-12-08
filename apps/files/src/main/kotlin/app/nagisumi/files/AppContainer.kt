// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.files

import android.content.Context
import app.nagisumi.core.crash.CrashLogStore
import app.nagisumi.core.files.FileRepository
import app.nagisumi.core.files.Trash
import app.nagisumi.core.media.data.db.MediaDatabase
import app.nagisumi.core.media.data.prefs.SettingsStore
import app.nagisumi.core.media.data.repo.LibraryRepository
import app.nagisumi.core.media.data.source.MediaSourceRegistry
import app.nagisumi.core.servers.accounts.AccountStore
import app.nagisumi.core.servers.accounts.CredentialStore
import app.nagisumi.core.servers.remote.RemoteAuth
import app.nagisumi.core.servers.remote.fs.RemoteStorage
import app.nagisumi.core.servers.remote.webdav.WebDavClient
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** Manual dependency container, as in the other suite apps. */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))
    val accounts = AccountStore(context, CredentialStore(context))
    val auth = RemoteAuth()
    val http = OkHttpClient.Builder().addInterceptor(auth.interceptor).build()
    private val sources = MediaSourceRegistry(context, accounts, WebDavClient(http))
    val settings = SettingsStore(context)
    val db = MediaDatabase.build(context)
    val trash = Trash(context, db)
    val library = LibraryRepository(context, db, sources, appScope, settings, trash)
    val files = FileRepository(context, RemoteStorage(accounts), trash)

    init {
        appScope.launch { trash.purgeExpired() }
    }
}
