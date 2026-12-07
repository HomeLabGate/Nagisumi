// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes

import android.content.Context
import app.nagisumi.core.crash.CrashLogStore
import app.nagisumi.notes.data.NotesRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Process-wide dependencies, constructed manually by [NotesApp]. */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))
    val notes = NotesRepository(context)
}
