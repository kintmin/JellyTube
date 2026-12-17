package com.kintmin.presentation.designsystem

import org.junit.Test

class TypeSourceTest {

    @Test
    fun `글자 크기와 스타일은 Type 에서만 정한다`() {
        val files = PresentationSources.files.filter { !it.path.startsWith("designsystem/theme/") }

        assertNoViolations(
            "MaterialTheme.typography 의 슬롯이나 Type 의 이름 있는 스타일을 쓰세요:",
            PresentationSources.violations(files, Regex("""\b\d+(\.\d+)?\.sp\b|\bTextStyle\(""")),
        )
    }
}
