package com.kintmin.presentation.designsystem

import org.junit.Test

class ShapeSourceTest {

    // CircleShape·RectangleShape 는 스케일이 아니라 기하 모양이라 허용한다.
    @Test
    fun `모서리 모양은 Shape 에서만 정한다`() {
        val files = PresentationSources.files.filter { !it.path.startsWith("designsystem/theme/") }

        assertNoViolations(
            "MaterialTheme.shapes 의 슬롯이나 Shape 의 이름 있는 모양을 쓰세요:",
            PresentationSources.violations(files, Regex("""\b(Absolute)?(RoundedCorner|CutCorner)Shape\(""")),
        )
    }
}
