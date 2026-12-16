package com.kintmin.presentation.designsystem

import org.junit.Test

class DependencyDirectionTest {

    private fun importOf(vararg packages: String) =
        Regex("""^import com\.kintmin\.(${packages.joinToString("|") { Regex.escape(it) }})\.""")

    @Test
    fun `designsystem 은 앱의 타입을 모른다`() {
        val files = PresentationSources.files.filter { it.path.startsWith("designsystem/") }
        val appTypes = importOf(
            "domain",
            "presentation.ui",
            "presentation.port",
            "presentation.component",
            "presentation.app_scope",
        )

        assertNoViolations("designsystem 은 앱의 개념을 받지 않습니다:", PresentationSources.violations(files, appTypes))
    }

    @Test
    fun `화면 밖의 공용 코드는 화면을 모른다`() {
        val shared = listOf("component/", "gesture/", "layout/")
        val files = PresentationSources.files.filter { file -> shared.any { file.path.startsWith(it) } }

        assertNoViolations(
            "화면 폴더의 것이 필요하면 공용 자리로 올리세요:",
            PresentationSources.violations(files, importOf("presentation.ui")),
        )
    }
}
