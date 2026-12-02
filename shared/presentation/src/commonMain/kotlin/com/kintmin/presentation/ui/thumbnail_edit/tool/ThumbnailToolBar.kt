package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme

/**
 * 캔버스 위에 떠 있는 도구 바. **자리는 사용자가 옮기지 않는다** — 스스로 움직이는 팔레트는
 * 어디 있었는지 매번 찾게 만든다.
 *
 * **고르는 것만 여기 둔다.** 되돌리기처럼 바로 실행되는 것은 상단에 있다 — 한 줄에 다 넣으면
 * 좁은 화면에서 끝이 잘린다.
 */
@Composable
fun ThumbnailToolBar(
    tool: ThumbnailTool?,
    onSelectTool: (ThumbnailTool?) -> Unit,
    onClickAddImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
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

            // 높이를 주지 않으면 세로로 끝까지 늘어나며 바 전체를 화면만큼 키운다.
            VerticalDivider(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .height(28.dp)
            )

            ToolBarEntry(label = "그림 넣기", isHighlighted = false) {
                IconButton(onClick = onClickAddImage) {
                    Icon(imageVector = Icons.Rounded.AddPhotoAlternate, contentDescription = "그림 넣기")
                }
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
    val isSelected = tool == target
    ToolBarEntry(label = label, isHighlighted = isSelected) {
        FilledTonalIconToggleButton(
            checked = isSelected,
            onCheckedChange = { checked -> onSelectTool(if (checked) target else null) },
            // 고르지 않은 것도 채워 두면 넷이 다 켜진 것처럼 보여 지금 쓰는 도구를 가리지 못한다.
            colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                containerColor = Color.Transparent,
            ),
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    }
}

/** 아이콘만으로는 어느 것이 지우개인지 읽히지 않아 이름을 함께 둔다. */
@Composable
private fun ToolBarEntry(
    label: String,
    isHighlighted: Boolean,
    button: @Composable () -> Unit,
) {
    Column(
        // 아이콘보다 좁아지면 옆 칸의 48dp 터치 자리와 겹쳐 엉뚱한 도구가 눌린다.
        modifier = Modifier.widthIn(min = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        button()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isHighlighted) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Preview
@Composable
private fun ThumbnailToolBarPreview() {
    JellyTubeTheme {
        ThumbnailToolBar(
            tool = ThumbnailTool.Pen,
            onSelectTool = {},
            onClickAddImage = {},
        )
    }
}
