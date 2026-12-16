package com.kintmin.presentation.designsystem

import org.junit.Test

class ColorSourceTest {

    private val palette = "designsystem/theme/color/JellyTubePalette.kt"

    // Transparent·Unspecified 는 색이 아니라 "칠하지 않음" 이라 허용한다.
    private val literal = Regex(
        """\bColor\((0x|\d)|\bColor\.(White|Black|Red|Green|Blue|Gray|DarkGray|LightGray|Yellow|Cyan|Magenta)\b""" +
            """|\bAndroidColor\.(?!TRANSPARENT\b)[A-Z]+|\bandroid\.graphics\.Color\.(?!TRANSPARENT\b)[A-Z]+""" +
            """|\bUIColor\.(?!clearColor\b)\w+Color\b""",
    )

    @Test
    fun `색 값은 팔레트에만 쓴다`() {
        val files = PresentationSources.files.filter { it.path != palette }

        assertNoViolations("팔레트에 더하고 역할로 쓰세요:", PresentationSources.violations(files, literal))
    }

    @Test
    fun `팔레트는 역할을 정하는 Colors 파일만 쓴다`() {
        val files = PresentationSources.files.filter { it.path != palette && !it.name.endsWith("Colors.kt") }

        assertNoViolations(
            "화면은 역할을 씁니다. 그 자리에만 쓰는 역할이면 가까운 ~Colors.kt 에 정하세요:",
            PresentationSources.violations(files, Regex("""\bJellyTubePalette\b""")),
        )
    }
}
