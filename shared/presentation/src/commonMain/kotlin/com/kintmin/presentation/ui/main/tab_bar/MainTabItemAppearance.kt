package com.kintmin.presentation.ui.main.tab_bar

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.presentation.ui.main.MainTabItem

private val NAV_ICON_SIZE = 22.dp
private val NAV_LABEL_FONT_SIZE = 11.sp

internal fun visibleTabs(isDebugTabVisible: Boolean): List<MainTabItem> =
    MainTabItem.entries.filter { it != MainTabItem.Debug || isDebugTabVisible }

/** 선택된 탭을 다시 누르는 동작은 눈에 보이지 않는다. 화면 낭독기에는 이름을 붙여 동작으로 알린다. */
internal fun Modifier.reselectAction(isSelected: Boolean, label: String?, onReselect: () -> Unit): Modifier =
    if (!isSelected || label == null) {
        this
    } else {
        semantics {
            customActions = listOf(CustomAccessibilityAction(label) { onReselect(); true })
        }
    }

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
internal fun TabIcon(tab: MainTabItem) {
    Icon(tab.icon, contentDescription = null, modifier = Modifier.size(NAV_ICON_SIZE))
}

@Composable
internal fun TabLabel(tab: MainTabItem, selected: Boolean) {
    Text(
        text = tab.label,
        fontSize = NAV_LABEL_FONT_SIZE,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
    )
}
