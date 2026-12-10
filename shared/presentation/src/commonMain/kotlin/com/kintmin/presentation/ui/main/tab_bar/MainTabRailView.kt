package com.kintmin.presentation.ui.main.tab_bar

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.main.MainTabItem

/** 가로 화면의 왼쪽 탭 막대. 가로에서 모자라는 높이를 아래 탭 막대가 먹지 않게 옆으로 세운다. */
@Composable
fun MainTabRail(
    selectedTab: MainTabItem,
    isDebugTabVisible: Boolean,
    onSelectTab: (MainTabItem) -> Unit,
    onReselectTab: (MainTabItem) -> Unit,
    reselectLabel: String? = null,
) {
    // WideNavigationRail 은 아이콘·라벨 위치를 96dp 폭 기준으로 고정해 계산해서, 폭을 줄이면
    // 인디케이터와 어긋난다. 80dp 가 기본인 NavigationRail 을 쓴다.
    // 창 가장자리 여백은 화면의 Scaffold 가 이미 준다.
    NavigationRail(windowInsets = WindowInsets(0)) {
        // 아래 탭 막대와 같은 이유로 색과 굵기를 함께 가른다.
        val colors = NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onSurface,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            unselectedIconColor = contentMuted,
            unselectedTextColor = contentMuted,
        )
        Spacer(modifier = Modifier.weight(1f))
        visibleTabs(isDebugTabVisible).forEach { tab ->
            val isSelected = tab == selectedTab
            NavigationRailItem(
                modifier = Modifier.reselectAction(isSelected, reselectLabel) { onReselectTab(tab) },
                icon = { TabIcon(tab) },
                label = { TabLabel(tab, selected = isSelected) },
                selected = isSelected,
                onClick = { if (isSelected) onReselectTab(tab) else onSelectTab(tab) },
                colors = colors,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Preview
@Composable
private fun MainTabRailPreview() {
    JellyTubeTheme {
        MainTabRail(selectedTab = MainTabItem.Playlist, isDebugTabVisible = true, onSelectTab = {}, onReselectTab = {})
    }
}
