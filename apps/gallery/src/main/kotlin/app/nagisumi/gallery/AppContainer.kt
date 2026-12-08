// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.gallery

import android.content.Context
import app.nagisumi.core.crash.CrashLogStore
import app.nagisumi.core.media.data.db.MediaDatabase
import app.nagisumi.core.media.data.prefs.SettingsStore
import app.nagisumi.core.media.data.repo.LibraryRepository
import app.nagisumi.core.media.data.source.MediaSourceRegistry
import app.nagisumi.core.servers.accounts.AccountStore
import app.nagisumi.core.servers.accounts.CredentialStore
import app.nagisumi.core.servers.remote.webdav.WebDavClient
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient

class AppContainer(context: Context) {
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val accounts = AccountStore(context, CredentialStore(context))
    private val sources = MediaSourceRegistry(context, accounts, WebDavClient(OkHttpClient()))
    val settings = SettingsStore(context)
    val library = LibraryRepository(context, MediaDatabase.build(context), sources, scope, settings)
}
