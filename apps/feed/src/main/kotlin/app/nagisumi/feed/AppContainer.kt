// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.feed

import android.content.Context
import app.nagisumi.core.crash.CrashLogStore
import app.nagisumi.core.files.Trash
import app.nagisumi.core.media.data.db.MediaDatabase
import app.nagisumi.core.media.data.prefs.FeedStateStore
import app.nagisumi.core.media.data.prefs.SettingsStore
import app.nagisumi.core.media.data.repo.DuplicateRepository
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
import app.nagisumi.feed.ui.watchLaterPreferences

class AppContainer(context: Context) {
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val accounts = AccountStore(context, CredentialStore(context))
    private val sources = MediaSourceRegistry(context, accounts, WebDavClient(OkHttpClient()))
    internal val watchLater = context.applicationContext.watchLaterPreferences
    val feedState = FeedStateStore(context)
    val settings = SettingsStore(context)
    private val database = MediaDatabase.build(context)
    val trash = Trash(context, database)
    val library = LibraryRepository(
        context,
        database,
        sources,
        appScope,
        settings,
        trash,
    )
    val duplicates = DuplicateRepository(database, library)
}
