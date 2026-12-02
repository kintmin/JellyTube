package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme

/**
 * 캔버스 위에 떠 있는 도구 바. **자리는 사용자가 옮기지 않는다** — 스스로 움직이는 팔레트는
 * 어디 있었는지 매번 찾게 만든다. 가릴 때는 아래에서 치우는 쪽이 싸다.
 */
@Composable
fun ThumbnailToolBar(
    isCropMode: Boolean,
    onToggleCropMode: (Boolean) -> Unit,
    onClickFitToScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(16.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconToggleButton(
                checked = isCropMode,
                onCheckedChange = onToggleCropMode,
            ) {
                Icon(imageVector = Icons.Rounded.Crop, contentDescription = "자르기")
            }
            IconButton(onClick = onClickFitToScreen) {
                Icon(imageVector = Icons.Rounded.FitScreen, contentDescription = "전체 맞춤")
            }
        }
    }
}

@Preview
@Composable
private fun ThumbnailToolBarPreview() {
    JellyTubeTheme {
        ThumbnailToolBar(
            isCropMode = true,
            onToggleCropMode = {},
            onClickFitToScreen = {},
        )
    }
}
