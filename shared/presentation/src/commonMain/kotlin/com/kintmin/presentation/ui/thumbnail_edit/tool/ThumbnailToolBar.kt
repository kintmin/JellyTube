package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme

/**
 * 캔버스 위에 떠 있는 도구 바. **자리는 사용자가 옮기지 않는다** — 스스로 움직이는 팔레트는
 * 어디 있었는지 매번 찾게 만든다.
 */
@Composable
fun ThumbnailToolBar(
    tool: ThumbnailTool?,
    canUndo: Boolean,
    canRedo: Boolean,
    onSelectTool: (ThumbnailTool?) -> Unit,
    onClickAddImage: () -> Unit,
    onClickUndo: () -> Unit,
    onClickRedo: () -> Unit,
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
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolToggle(
                icon = Icons.Rounded.Crop,
                label = "자르기",
                target = ThumbnailTool.Crop,
                tool = tool,
                onSelectTool = onSelectTool,
            )
            ToolToggle(
                icon = Icons.Rounded.Brush,
                label = "펜",
                target = ThumbnailTool.Pen,
                tool = tool,
                onSelectTool = onSelectTool,
            )
            ToolToggle(
                icon = Icons.Rounded.CleaningServices,
                label = "지우개",
                target = ThumbnailTool.Erase,
                tool = tool,
                onSelectTool = onSelectTool,
            )
            ToolToggle(
                icon = Icons.Rounded.Layers,
                label = "그림 다루기",
                target = ThumbnailTool.Layer,
                tool = tool,
                onSelectTool = onSelectTool,
            )

            // 그림 넣기는 고르는 것이 아니라 바로 하는 일이라 토글이 아니다.
            IconButton(onClick = onClickAddImage) {
                Icon(imageVector = Icons.Rounded.AddPhotoAlternate, contentDescription = "그림 넣기")
            }

            // 높이를 주지 않으면 세로로 끝까지 늘어나며 바 전체를 화면만큼 키운다.
            VerticalDivider(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(24.dp)
            )

            IconButton(onClick = onClickUndo, enabled = canUndo) {
                Icon(imageVector = Icons.AutoMirrored.Rounded.Undo, contentDescription = "되돌리기")
            }
            IconButton(onClick = onClickRedo, enabled = canRedo) {
                Icon(imageVector = Icons.AutoMirrored.Rounded.Redo, contentDescription = "다시하기")
            }
            IconButton(onClick = onClickFitToScreen) {
                Icon(imageVector = Icons.Rounded.FitScreen, contentDescription = "전체 맞춤")
            }
        }
    }
}

/** 고른 것을 다시 누르면 해제한다 — 보기만 하는 상태로 돌아갈 길이 필요하다. */
@Composable
private fun ToolToggle(
    icon: ImageVector,
    label: String,
    target: ThumbnailTool,
    tool: ThumbnailTool?,
    onSelectTool: (ThumbnailTool?) -> Unit,
) {
    FilledTonalIconToggleButton(
        checked = tool == target,
        onCheckedChange = { checked -> onSelectTool(if (checked) target else null) },
    ) {
        Icon(imageVector = icon, contentDescription = label)
    }
}

@Preview
@Composable
private fun ThumbnailToolBarPreview() {
    JellyTubeTheme {
        ThumbnailToolBar(
            tool = ThumbnailTool.Pen,
            canUndo = true,
            canRedo = false,
            onSelectTool = {},
            onClickAddImage = {},
            onClickUndo = {},
            onClickRedo = {},
            onClickFitToScreen = {},
        )
    }
}
