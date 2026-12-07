// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.core.update.update

import app.nagisumi.core.contracts.SuiteCatalogAsset
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApkLogicTest {
    private fun asset(abi: String) = SuiteCatalogAsset(
        abi = abi,
        file = "$abi.apk",
        sizeBytes = 100,
        sha256 = "00",
    )

    @Test
    fun abiPickerFollowsDevicePreferenceThenUniversal() {
        val assets = listOf(asset("universal"), asset("armeabi-v7a"), asset("arm64-v8a"))

        assertEquals(
            "arm64-v8a",
            AbiPicker.pick(assets, arrayOf("x86_64", "arm64-v8a", "armeabi-v7a"))?.abi,
        )
        assertEquals(
            "armeabi-v7a",
            AbiPicker.pick(assets, listOf("x86_64", "armeabi-v7a"))?.abi,
        )
        assertEquals("universal", AbiPicker.pick(assets, listOf("x86_64"))?.abi)
        assertNull(AbiPicker.pick(listOf(asset("arm64-v8a")), listOf("x86_64")))
    }

    @Test
    fun sha256HashesFilesAndCertificateBytes() {
        val file = Files.createTempFile("nagisumi-sha256", ".apk").toFile()
        try {
            file.writeText("abc")
            assertEquals(ABC_SHA256, ApkVerifier.sha256(file))
            assertEquals(ABC_SHA256, ApkVerifier.sha256("abc".toByteArray()))
            assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                ApkVerifier.sha256(ByteArray(0)),
            )
        } finally {
            file.delete()
        }
    }

    private companion object {
        const val ABC_SHA256 = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    }
}
