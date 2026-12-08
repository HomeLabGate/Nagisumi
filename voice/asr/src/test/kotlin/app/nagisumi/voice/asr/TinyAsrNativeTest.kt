// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.voice.asr

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class TinyAsrNativeTest {

    @Test
    fun withoutNativeLibrary_isUnavailableWithLoadError() {
        // JVM unit tests never have the Android .so on the library path, the same
        // situation as a build made with -Pnagisumi.skipNative=true.
        assertFalse(TinyAsrNative.isAvailable)
        assertNotNull(TinyAsrNative.loadError)
    }
}
