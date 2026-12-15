package com.kintmin.presentation.platform.screen

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WindowSizeSourceTest {

    // 호스트 테스트는 모듈 디렉터리에서 돈다.
    private val commonMain = File("src/commonMain/kotlin/com/kintmin/presentation")

    @Test
    fun `공통 화면은 창 크기를 LocalWindowInfo 에서 직접 읽지 않는다`() {
        assertTrue("소스 경로를 찾지 못했습니다: ${commonMain.absolutePath}", commonMain.isDirectory)

        val violations = commonMain.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    "${file.relativeTo(commonMain)}:${index + 1}: ${line.trim()}".takeIf { "LocalWindowInfo" in line }
                }
            }
            .toList()

        assertTrue(violations.joinToString("\n", prefix = "windowSize() 를 쓰세요:\n"), violations.isEmpty())
    }
}
