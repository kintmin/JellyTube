package com.kintmin.presentation.ui.main.tab_bar

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.main.MainTabItem

private val NAV_ICON_SIZE = 22.dp
private val NAV_LABEL_FONT_SIZE = 11.sp

/** 세로 화면의 아래 탭 막대. */
@Composable
fun MainBottomTabBar(
    selectedTab: MainTabItem,
    isDebugTabVisible: Boolean,
    onSelectTab: (MainTabItem) -> Unit,
    onReselectTab: (MainTabItem) -> Unit,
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
            ShortNavigationBarItem(
                icon = { TabIcon(tab) },
                label = { TabLabel(tab, selected = tab == selectedTab) },
                selected = tab == selectedTab,
                onClick = { if (tab == selectedTab) onReselectTab(tab) else onSelectTab(tab) },
                colors = colors,
            )
        }
    }
}

/** 가로 화면의 왼쪽 탭 막대. 가로에서 모자라는 높이를 아래 탭 막대가 먹지 않게 옆으로 세운다. */
@Composable
fun MainTabRail(
    selectedTab: MainTabItem,
    isDebugTabVisible: Boolean,
    onSelectTab: (MainTabItem) -> Unit,
    onReselectTab: (MainTabItem) -> Unit,
) {
    // 창 가장자리 여백은 화면의 Scaffold 가 이미 준다.
    WideNavigationRail(windowInsets = WindowInsets(0)) {
        // 아래 탭 막대와 같은 이유로 색과 굵기를 함께 가른다.
        val colors = WideNavigationRailItemDefaults.colors().copy(
            selectedIconColor = MaterialTheme.colorScheme.onSurface,
            selectedTextColor = MaterialTheme.colorScheme.onSurface,
            unselectedIconColor = contentMuted,
            unselectedTextColor = contentMuted,
        )
        visibleTabs(isDebugTabVisible).forEach { tab ->
            WideNavigationRailItem(
                railExpanded = false,
                icon = { TabIcon(tab) },
                label = { TabLabel(tab, selected = tab == selectedTab) },
                selected = tab == selectedTab,
                onClick = { if (tab == selectedTab) onReselectTab(tab) else onSelectTab(tab) },
                colors = colors,
            )
        }
    }
}

private fun visibleTabs(isDebugTabVisible: Boolean): List<MainTabItem> =
    MainTabItem.entries.filter { it != MainTabItem.Debug || isDebugTabVisible }

private val MainTabItem.icon: ImageVector
    get() = when (this) {
        MainTabItem.Search -> Icons.Rounded.Search
        MainTabItem.Playlist -> Icons.Rounded.VideoLibrary
        MainTabItem.Debug -> Icons.Rounded.BugReport
    }

private val MainTabItem.label: String
    get() = when (this) {
        MainTabItem.Search -> "음원추가"
        MainTabItem.Playlist -> "플레이리스트"
        MainTabItem.Debug -> "테스트뷰"
    }

@Composable
private fun TabIcon(tab: MainTabItem) {
    Icon(tab.icon, contentDescription = null, modifier = Modifier.size(NAV_ICON_SIZE))
}

@Composable
private fun TabLabel(tab: MainTabItem, selected: Boolean) {
    Text(
        text = tab.label,
        fontSize = NAV_LABEL_FONT_SIZE,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
    )
}

@Preview
@Composable
private fun MainBottomTabBarPreview() {
    JellyTubeTheme {
        MainBottomTabBar(selectedTab = MainTabItem.Playlist, isDebugTabVisible = true, onSelectTab = {}, onReselectTab = {})
    }
}

@Preview
@Composable
private fun MainTabRailPreview() {
    JellyTubeTheme {
        MainTabRail(selectedTab = MainTabItem.Playlist, isDebugTabVisible = true, onSelectTab = {}, onReselectTab = {})
    }
}
