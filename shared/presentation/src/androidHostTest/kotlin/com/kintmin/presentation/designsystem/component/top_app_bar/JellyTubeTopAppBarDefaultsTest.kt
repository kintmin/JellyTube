package com.kintmin.presentation.designsystem.component.top_app_bar

import com.kintmin.presentation.designsystem.theme.TopAppBarDetailTitleStyle
import com.kintmin.presentation.designsystem.theme.TopAppBarRootTitleStyle
import org.junit.Assert.assertTrue
import org.junit.Test

class JellyTubeTopAppBarDefaultsTest {

    // 배율 1.0 에서 1sp 와 1dp 가 같으므로 값으로 견준다.
    private val lowestBar = minOf(JellyTubeTopAppBarDefaults.height.value, JellyTubeTopAppBarDefaults.compactHeight.value)

    @Test
    fun `제목 라인 높이는 글꼴 배율이 두 배가 되어도 가장 낮은 상단바를 넘지 않는다`() {
        assertTrue(TopAppBarRootTitleStyle.lineHeight.value * 2 <= lowestBar)
        assertTrue(TopAppBarDetailTitleStyle.lineHeight.value * 2 <= lowestBar)
    }

    @Test
    fun `아이콘은 가장 낮은 상단바 안에 들어간다`() {
        assertTrue(JellyTubeTopAppBarDefaults.iconSize.value <= lowestBar)
    }
}
