package com.kintmin.presentation

import org.junit.Test

class ColorSourceTest {

    // 코드로 그린 그림의 물감은 화면의 역할이 아니라 그림의 일부다.
    private val paintings = "component/sea_creature/drawing/"

    // Transparent·Unspecified 는 색이 아니라 "칠하지 않음" 이라 허용한다.
    private val literal = Regex(
        """\bColor\((0x|\d)|\bColor\.(White|Black|Red|Green|Blue|Gray|DarkGray|LightGray|Yellow|Cyan|Magenta)\b""" +
            """|\bAndroidColor\.(?!TRANSPARENT\b)[A-Z]+|\bandroid\.graphics\.Color\.(?!TRANSPARENT\b)[A-Z]+""" +
            """|\bUIColor\.(?!clearColor\b)\w+Color\b""",
    )

    @Test
    fun `색 값은 팔레트에만 쓴다`() {
        val files = PresentationSources.files.filter { !it.path.startsWith(paintings) }

        assertNoViolations("팔레트에 더하고 역할로 쓰세요:", PresentationSources.violations(files, literal))
    }

    @Test
    fun `팔레트는 역할을 정하는 Colors 파일만 쓴다`() {
        val files = PresentationSources.files.filter { !it.name.endsWith("Colors.kt") }

        assertNoViolations(
            "화면은 역할을 씁니다. 그 자리에만 쓰는 역할이면 가까운 ~Colors.kt 에 정하세요:",
            PresentationSources.violations(files, Regex("""\bJellyTubePalette\b""")),
        )
    }
}
