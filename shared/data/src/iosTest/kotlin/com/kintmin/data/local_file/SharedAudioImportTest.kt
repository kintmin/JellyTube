package com.kintmin.data.local_file

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToFile
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalForeignApi::class)
class SharedAudioImportTest {

    private val fileManager = FileManagerImpl()
    private val sourcePath = NSTemporaryDirectory() + "song title.mp3"
    private var importedPath: String? = null

    @AfterTest
    fun cleanUp() {
        NSFileManager.defaultManager.removeItemAtPath(sourcePath, error = null)
        importedPath?.let { NSFileManager.defaultManager.removeItemAtPath(it, error = null) }
    }

    @Test
    fun `시스템이 넘긴 사본은 음원 폴더로 옮겨 사본을 남기지 않는다`() = runTest {
        @Suppress("CAST_NEVER_SUCCEEDS")
        (NSString.create(string = "abc") as NSString)
            .writeToFile(sourcePath, atomically = true, encoding = NSUTF8StringEncoding, error = null)

        val imported = fileManager
            .copyAudioFromContentUri(NSURL.fileURLWithPath(sourcePath).absoluteString!!)
            .getOrThrow()
        importedPath = fileManager.getAudioFileFullPath(imported.fileNameWithExt).getOrThrow()

        assertFalse(NSFileManager.defaultManager.fileExistsAtPath(sourcePath))
        assertTrue(NSFileManager.defaultManager.fileExistsAtPath(importedPath!!))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", imported.sha256Hex)
        assertEquals("song title", imported.title)
    }
}
