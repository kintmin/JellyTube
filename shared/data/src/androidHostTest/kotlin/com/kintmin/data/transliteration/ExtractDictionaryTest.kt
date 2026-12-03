package com.kintmin.data.transliteration

import kotlinx.coroutines.test.runTest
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
    fun extractsDecompressedContent() = runTest {
        val file = extractDictionary(directory, "1") { gzip("first") }

        assertArrayEquals("first".encodeToByteArray(), fileSystem.read(file) { readByteArray() })
    }

    @Test
    fun reusesExtractedFile_withoutReadingResourceAgain() = runTest {
        val file = extractDictionary(directory, "1") { gzip("first") }
        var reads = 0

        val again = extractDictionary(directory, "1") { reads++; gzip("first") }

        assertEquals(file, again)
        assertEquals(0, reads)
    }

    @Test
    fun changedDictionary_replacesOldFile() = runTest {
        val old = extractDictionary(directory, "1") { gzip("first") }

        val new = extractDictionary(directory, "2") { gzip("second") }

        assertFalse(fileSystem.exists(old))
        assertEquals("second", fileSystem.read(new) { readUtf8() })
        assertEquals(listOf(new), fileSystem.list(directory))
    }

    private fun gzip(text: String): ByteArray =
        ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.encodeToByteArray()) } }.toByteArray()
}
