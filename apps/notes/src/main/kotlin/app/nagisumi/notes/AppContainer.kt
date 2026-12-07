// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.notes

import android.content.Context
import app.nagisumi.core.crash.CrashLogStore
import java.io.File

/** Process-wide dependencies, constructed manually by [NotesApp]. */
class AppContainer(context: Context) {
    val crashLog = CrashLogStore(File(context.filesDir, "crash-logs"))
}
