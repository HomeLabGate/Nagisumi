// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.media.core.hash

import java.io.InputStream

/** Random-access contract shared by media sources and the duplicate-detection algorithms. */
object DuplicateFinder {
    interface ByteSource {
        val size: Long
        fun readRange(offset: Long, length: Int): ByteArray
        fun openStream(): InputStream
    }
}
