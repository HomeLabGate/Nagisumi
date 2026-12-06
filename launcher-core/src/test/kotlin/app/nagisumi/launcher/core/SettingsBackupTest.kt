// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
    private val a = AppKey("com.example.a", "A", 0)

    private val sample = LauncherSettings(
        dock = listOf(a, null, null, null),
        hidden = setOf(AppKey("com.example.b", "B", 0)),
        renamed = mapOf(a to "Alpha"),
        drawerColumns = 5,
        openKeyboardOnDrawer = true,
        dockInitialized = true,
        widgets = listOf(3, 4),
    )

    @Test
    fun roundTripKeepsSettingsButNotWidgetIds() {
        val result = SettingsBackup.import(SettingsBackup.export(sample))
        assertEquals(Outcome.Success(sample.copy(widgets = emptyList())), result)
    }

    @Test
    fun backupWithoutKeyboardKeyRestoresOff() {
        val text = """
            {"format":"nagisumi-launcher-settings","schemaVersion":1,"settings":{}}
        """.trimIndent()
        val restored = SettingsBackup.import(text) as Outcome.Success<LauncherSettings>
        assertFalse(restored.value.openKeyboardOnDrawer)
    }

    @Test
    fun wrongFormatIsRejected() {
        val text = """{"format":"something-else","schemaVersion":1,"settings":{}}"""
        assertEquals(Outcome.Failure(BackupError.WrongFormat), SettingsBackup.import(text))
    }

    @Test
    fun notJsonIsRejected() {
        assertEquals(Outcome.Failure(BackupError.NotJson), SettingsBackup.import("hello"))
    }

    @Test
    fun tooBigIsRejected() {
        val big = "x".repeat(SettingsBackup.MAX_BYTES + 1)
        assertEquals(Outcome.Failure(BackupError.TooBig), SettingsBackup.import(big))
    }

    @Test
    fun newerSchemaIsRejected() {
        val text = """{"format":"nagisumi-launcher-settings","schemaVersion":99,"settings":{}}"""
        assertEquals(Outcome.Failure(BackupError.NewerSchema), SettingsBackup.import(text))
    }

    @Test
    fun exportNamesFormatAndVersion() {
        val text = SettingsBackup.export(LauncherSettings())
        assertTrue("nagisumi-launcher-settings" in text)
        assertTrue("\"schemaVersion\": 1" in text)
    }
}
