package com.kintmin.data.transliteration

import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.zip.GZIPOutputStream

class ExtractDictionaryTest {

    private val fileSystem = FileSystem.SYSTEM
    private val directory: Path = Files.createTempDirectory("ipadic").toOkioPath()

    @Test
    fun extractsDecompressedContent() {
        val file = extractDictionary(gzip("first"), directory)

        assertArrayEquals("first".encodeToByteArray(), fileSystem.read(file) { readByteArray() })
    }

    @Test
    fun reusesExtractedFile_withoutDecompressingAgain() {
        val file = extractDictionary(gzip("first"), directory)
        fileSystem.write(file) { writeUtf8("kept") }

        val again = extractDictionary(gzip("first"), directory)

        assertEquals(file, again)
        assertEquals("kept", fileSystem.read(again) { readUtf8() })
    }

    @Test
    fun changedDictionary_replacesOldFile() {
        val old = extractDictionary(gzip("first"), directory)

        val new = extractDictionary(gzip("second"), directory)

        assertFalse(fileSystem.exists(old))
        assertEquals("second", fileSystem.read(new) { readUtf8() })
        assertEquals(listOf(new), fileSystem.list(directory))
    }

    private fun gzip(text: String): ByteArray =
        ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.encodeToByteArray()) } }.toByteArray()
}
