package com.kintmin.data.file_share

import com.kintmin.data.local_file.FileManager
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import okio.source
import java.io.File

/** 파일 시스템 경로만 읽는 FileManager. 서버가 실제 파일을 보내게 한다. */
internal fun pathFileManager(): FileManager = mockk {
    coEvery { getFileSizeBytes(any()) } answers {
        runCatching { File(firstArg<String>()).also { check(it.isFile) }.length() }
    }
    every { openForReading(any()) } answers { runCatching { File(firstArg<String>()).source() } }
}
