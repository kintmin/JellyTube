package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.app_setting.model.PlaylistViewMode
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentSubtle
import com.kintmin.presentation.ui.common.JellyTubeDropdownMenu

/** 아이콘은 다음이 아니라 지금 보기 방식을 그린다. 고르는 것은 펼친 메뉴에서 이름을 보고 한다. */
@Composable
fun PlaylistViewModeActionView(
    selected: PlaylistViewMode,
    onSelect: (PlaylistViewMode) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = selected.icon(),
                contentDescription = "보기 방식: ${selected.label()}",
                tint = contentSubtle,
            )
        }

        JellyTubeDropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
        ) {
            PlaylistViewMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(mode.label()) },
                    leadingIcon = { Icon(imageVector = mode.icon(), contentDescription = null) },
                    trailingIcon = if (mode == selected) {
                        { Icon(imageVector = Icons.Rounded.Check, contentDescription = "선택됨") }
                    } else {
                        null
                    },
                    onClick = {
                        isExpanded = false
                        onSelect(mode)
                    },
                )
            }
        }
    }
}

private fun PlaylistViewMode.label(): String = when (this) {
    PlaylistViewMode.LIST -> "리스트"
    PlaylistViewMode.GRID -> "격자"
    PlaylistViewMode.COMPACT_GRID -> "작은 격자"
}

private fun PlaylistViewMode.icon(): ImageVector = when (this) {
    PlaylistViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
    PlaylistViewMode.GRID -> Icons.Rounded.GridView
    PlaylistViewMode.COMPACT_GRID -> Icons.Rounded.Apps
}

@Preview
@Composable
fun PlaylistViewModeActionViewPreview() {
    JellyTubeTheme {
        PlaylistViewModeActionView(selected = PlaylistViewMode.GRID, onSelect = {})
    }
}
