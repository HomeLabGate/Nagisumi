// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.office

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.xmlpull.v1.XmlPullParserFactory
import java.io.IOException
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class OfficeLocationTest {
    @Test fun aShorterDocumentCannotRestoreAnInvalidPageOrRow() {
        val position = OfficeLocation(index = 14, sheet = "Second", row = 92, xDp = 8600)
        assertEquals(1, position.validIndex(2))
        assertEquals(7, position.rowIndex(8))
        assertEquals(0, position.validIndex(0))
        assertEquals(0, position.sheetIndex(listOf("Second", "First")))
    }

    @Test fun genericTypesStillUseRecognizedFilenames() {
        assertNull(OfficeFormat.fromMime("application/octet-stream"))
        assertEquals(OfficeFormat.PDF, OfficeFormat.detect("Sample.PDF"))
        assertEquals(OfficeFormat.DOCX, OfficeFormat.detect("Sample.docx"))
        assertEquals(OfficeFormat.XLSX, OfficeFormat.detect("Sample.xlsx"))
        assertEquals(OfficeFormat.PPTX, OfficeFormat.detect("Sample.pptx"))
        assertNull(OfficeFormat.detect("Unrelated.zip"))
    }

    @Test(expected = IOException::class)
    fun missingDeclaredSlideIsNotRenderedAsAnEmptySlide() {
        val oldFactory = Xml.factory
        Xml.factory = { XmlPullParserFactory.newInstance().newPullParser() }
        val file = Files.createTempFile("synthetic-missing-slide", ".pptx").toFile()
        try {
            ZipOutputStream(file.outputStream()).use { zip ->
                fun add(path: String, contents: String) {
                    zip.putNextEntry(ZipEntry(path))
                    zip.write(contents.toByteArray())
                    zip.closeEntry()
                }
                add("ppt/presentation.xml",
                    """<p:presentation xmlns:p="urn:test:p" xmlns:r="urn:test:r">
                      <p:sldIdLst><p:sldId id="1" r:id="rId1"/></p:sldIdLst>
                    </p:presentation>""")
                add("ppt/_rels/presentation.xml.rels",
                    """<Relationships><Relationship Id="rId1" Target="slides/slide1.xml"/></Relationships>""")
            }
            OoxmlPackage(java.util.zip.ZipFile(file)).use { Pptx.parse(it) }
        } finally {
            Xml.factory = oldFactory
            file.delete()
        }
    }
}
