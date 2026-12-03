package com.kintmin.data.local_file

import org.junit.Assert.assertEquals
import org.junit.Test

class ExportFileNameTest {

    private fun resolve(existingSizes: Map<String, Long>, sourceSize: Long = 100) =
        ExportFileName.resolve("곡", "mp3", sourceSize, existingSizes, maxConflictRetry = 3)

    @Test
    fun `아무것도 없으면 원래 이름을 쓴다`() {
        assertEquals("곡.mp3", resolve(emptyMap()))
    }

    @Test
    fun `같은 이름에 같은 크기면 그 이름을 재사용한다`() {
        assertEquals("곡.mp3", resolve(mapOf("곡.mp3" to 100)))
    }

    @Test
    fun `같은 이름에 크기가 다르면 비어 있는 번호를 붙인다`() {
        assertEquals("곡 (2).mp3", resolve(mapOf("곡.mp3" to 1, "곡 (1).mp3" to 2)))
    }

    @Test
    fun `원래 이름이 보이지 않아도 같은 크기의 번호 붙은 사본을 재사용한다`() {
        // 재설치 뒤에는 원래 이름이 이 앱 소유가 아니라 보이지 않고, 이 앱이 넣은 사본만 보인다.
        assertEquals("곡 (1).mp3", resolve(mapOf("곡 (1).mp3" to 100)))
    }

    @Test
    fun `같은 크기의 사본이 있으면 앞의 빈 이름보다 우선한다`() {
        assertEquals("곡 (2).mp3", resolve(mapOf("곡 (1).mp3" to 1, "곡 (2).mp3" to 100)))
    }

    @Test(expected = Exception::class)
    fun `번호를 다 써도 빈 이름이 없으면 실패한다`() {
        resolve(mapOf("곡.mp3" to 1, "곡 (1).mp3" to 1, "곡 (2).mp3" to 1, "곡 (3).mp3" to 1))
    }
}
