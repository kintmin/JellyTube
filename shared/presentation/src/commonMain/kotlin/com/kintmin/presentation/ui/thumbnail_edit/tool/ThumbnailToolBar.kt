package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
                label = "레이어",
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

            ToolBarEntry(
                icon = Icons.Rounded.AddPhotoAlternate,
                label = "그림 넣기",
                isSelected = false,
                modifier = Modifier.clickable(onClick = onClickAddImage),
            )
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
    ToolBarEntry(
        icon = icon,
        label = label,
        isSelected = isSelected,
        modifier = Modifier.selectable(
            selected = isSelected,
            onClick = { onSelectTool(if (isSelected) null else target) },
        ),
    )
}

/**
 * 아이콘과 이름이 한 칸이다. 아이콘만으로는 어느 것이 지우개인지 읽히지 않는다.
 *
 * **누르는 것은 칸 전체다.** 아이콘 버튼 컴포넌트를 쓰면 보이지 않는 48dp 터치 상자가 아이콘과
 * 이름 사이를 벌리는데, 칸이 그 몫을 대신 채우면 둘을 붙여 놓고도 터치 자리가 좁아지지 않는다.
 * 이름을 눌러도 골라지는 것은 덤이다.
 */
@Composable
private fun ToolBarEntry(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = Modifier
            // 아이콘보다 좁아지면 옆 칸의 터치 자리와 겹쳐 엉뚱한 도구가 눌린다.
            .widthIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .then(modifier)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(ICON_SLOT_DP.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                // 이름이 바로 아래 있고 칸 하나가 한 덩어리로 읽힌다.
                contentDescription = null,
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/** 아이콘을 담는 원의 지름. 고른 것은 이 원이 채워진다. */
private const val ICON_SLOT_DP = 32f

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
