package com.kintmin.presentation.ui.main.tab_bar

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.ui.main.MainTabItem

private val NAV_ICON_SIZE = 22.dp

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
        MainTabItem.AddAudio -> Icons.Rounded.Download
        MainTabItem.MusicMaking -> Icons.Rounded.Piano
        MainTabItem.MusicLab -> Icons.Rounded.Science
    }

private val MainTabItem.label: String
    get() = when (this) {
        MainTabItem.Search -> "유튜브"
        MainTabItem.Playlist -> "플레이리스트"
        MainTabItem.AddAudio -> "가져오기"
        MainTabItem.MusicMaking -> "음악 만들기"
        MainTabItem.MusicLab -> "뮤직랩"
    }

@Composable
internal fun TabIcon(tab: MainTabItem) {
    Icon(tab.icon, contentDescription = null, modifier = Modifier.size(NAV_ICON_SIZE))
}

@Composable
internal fun TabLabel(tab: MainTabItem, selected: Boolean) {
    Text(
        text = tab.label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
    )
}
