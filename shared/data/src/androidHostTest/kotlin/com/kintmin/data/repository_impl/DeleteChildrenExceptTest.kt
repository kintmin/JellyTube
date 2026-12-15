package com.kintmin.data.repository_impl

import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DeleteChildrenExceptTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val fileSystem = FileSystem.SYSTEM

    @Test
    fun `지금 쓰는 파일만 남기고 옛 버전 파일을 지운다`() {
        val dir = folder.root.toOkioPath()
        listOf("1.30.0-rmvpe-int8.ort", "1.29.0-rmvpe-int8.ort", "1.30.0-rmvpe-int8.ort.tmp").forEach {
            fileSystem.write(dir / it) { writeUtf8("x") }
        }

        fileSystem.deleteChildrenExcept(dir, setOf("1.30.0-rmvpe-int8.ort"))

        assertEquals(listOf("1.30.0-rmvpe-int8.ort"), fileSystem.list(dir).map { it.name })
    }

    @Test
    fun `폴더가 아직 없으면 아무것도 하지 않는다`() {
        fileSystem.deleteChildrenExcept(folder.root.toOkioPath() / "없음", setOf("a"))
    }
}
