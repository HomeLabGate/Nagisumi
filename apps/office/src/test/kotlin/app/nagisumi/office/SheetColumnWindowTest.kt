// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office

import app.nagisumi.office.ui.SheetColumnWindow
import app.nagisumi.office.ui.sheetColumnWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetColumnWindowTest {
    @Test fun parserWidthDoesNotComposeInvisibleColumns() {
        assertEquals(SheetColumnWindow(0, 6), sheetColumnWindow(200, 0, 400, 100))
        assertEquals(SheetColumnWindow(98, 107), sheetColumnWindow(200, 10_050, 400, 100))
        assertEquals(SheetColumnWindow(194, 200), sheetColumnWindow(200, 19_600, 400, 100))
    }

    @Test fun rotatedViewportClampsTheSavedOffsetWithinTheLastColumn() {
        val last = sheetColumnWindow(200, 19_600, 800, 100)
        assertEquals(200, last.endExclusive)
        assertTrue(last.endExclusive - last.first <= 12)
        assertEquals(SheetColumnWindow(0, 1), sheetColumnWindow(1, 99, 900, 140))
        assertEquals(SheetColumnWindow(0, 0), sheetColumnWindow(0, 0, 400, 100))
    }
}
