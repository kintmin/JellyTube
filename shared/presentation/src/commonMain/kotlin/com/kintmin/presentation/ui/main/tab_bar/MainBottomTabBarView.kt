package com.kintmin.presentation.ui.main.tab_bar

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.main.MainTabItem

/** 세로 화면의 아래 탭 막대. */
@Composable
fun MainBottomTabBar(
    selectedTab: MainTabItem,
    isDebugTabVisible: Boolean,
    onSelectTab: (MainTabItem) -> Unit,
    onReselectTab: (MainTabItem) -> Unit,
    reselectLabel: String? = null,
) {
    // NavigationBar(80dp)는 높이를 줄이면 아이템이 잘린다. 64dp 짜리는 별도 컴포넌트다.
    // 아이템은 아이콘을 위에서부터 고정 배치해 내용이 줄면 그만큼 아래가 빈다. 그래서 조금만 줄인다.
    ShortNavigationBar {
        // 이 테마는 선택·비선택 아이콘 토큰이 모두 gray100 이라 기본값으로 두면 두 상태가
        // 같은 색이 된다. 색을 가르고, 색 하나에만 기대지 않도록 굵기로 한 번 더 가른다.
        val colors = ShortNavigationBarItemDefaults.colors().copy(
            selectedIconColor = MaterialTheme.colorScheme.onSurface,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            unselectedIconColor = contentMuted,
            unselectedTextColor = contentMuted,
        )
        visibleTabs(isDebugTabVisible).forEach { tab ->
            val isSelected = tab == selectedTab
            ShortNavigationBarItem(
                modifier = Modifier.reselectAction(isSelected, reselectLabel) { onReselectTab(tab) },
                icon = { TabIcon(tab) },
                label = { TabLabel(tab, selected = isSelected) },
                selected = isSelected,
                onClick = { if (isSelected) onReselectTab(tab) else onSelectTab(tab) },
                colors = colors,
            )
        }
    }
}

@Preview
@Composable
private fun MainBottomTabBarPreview() {
    JellyTubeTheme {
        MainBottomTabBar(selectedTab = MainTabItem.Playlist, isDebugTabVisible = true, onSelectTab = {}, onReselectTab = {})
    }
}
