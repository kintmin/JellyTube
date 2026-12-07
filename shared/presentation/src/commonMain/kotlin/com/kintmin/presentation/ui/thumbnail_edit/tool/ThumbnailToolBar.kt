package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material3.HorizontalDivider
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
 *
 * [isVertical] 이면 세워서 옆 가장자리에 둔다. 가로 화면에서는 높이가 모자란다.
 */
@Composable
fun ThumbnailToolBar(
    tool: ThumbnailTool?,
    isPanelExpanded: Boolean,
    isVertical: Boolean,
    onClickTool: (ThumbnailTool) -> Unit,
    onClickMove: () -> Unit,
    onClickAddImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(
            if (isVertical) PaddingValues(8.dp) else PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ),
        // 하이라이트가 이 모양 안에서 같은 중심으로 둥글어야 해서 값으로 쓴다.
        shape = RoundedCornerShape(TOOL_BAR_CORNER_DP.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
    ) {
        val entries = @Composable {
            ToolBarEntry(
                icon = Icons.Rounded.PanTool,
                label = "이동",
                isSelected = tool == null,
                modifier = Modifier.selectable(selected = tool == null, onClick = onClickMove),
            )
            ToolToggle(
                icon = Icons.Rounded.Crop,
                label = "자르기",
                target = ThumbnailTool.Crop,
                tool = tool,
                isPanelExpanded = isPanelExpanded,
                onClickTool = onClickTool,
            )
            ToolToggle(
                icon = Icons.Rounded.Brush,
                label = "펜",
                target = ThumbnailTool.Pen,
                tool = tool,
                isPanelExpanded = isPanelExpanded,
                onClickTool = onClickTool,
            )
            ToolToggle(
                icon = Icons.Rounded.CleaningServices,
                label = "지우개",
                target = ThumbnailTool.Erase,
                tool = tool,
                isPanelExpanded = isPanelExpanded,
                onClickTool = onClickTool,
            )
            ToolToggle(
                icon = Icons.Rounded.Layers,
                label = "레이어",
                target = ThumbnailTool.Layer,
                tool = tool,
                isPanelExpanded = isPanelExpanded,
                onClickTool = onClickTool,
            )

            // 길이를 주지 않으면 바 전체를 화면만큼 키운다.
            if (isVertical) {
                HorizontalDivider(
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .width(24.dp)
                )
            } else {
                VerticalDivider(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .height(24.dp)
                )
            }

            ToolBarEntry(
                icon = Icons.Rounded.AddPhotoAlternate,
                label = "사진",
                isSelected = false,
                modifier = Modifier.clickable(onClick = onClickAddImage),
            )
        }

        // 사방을 같은 만큼 띄운다. 하이라이트의 모서리를 바와 같은 중심으로 둥글게 하려면
        // 이 간격만큼 반지름을 줄이면 된다.
        if (isVertical) {
            Column(
                // 글꼴을 키운 기기에서 화면보다 길어지면 잘리는 대신 밀어 본다.
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(TOOL_BAR_INSET_DP.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { entries() }
        } else {
            Row(
                modifier = Modifier.padding(TOOL_BAR_INSET_DP.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { entries() }
        }
    }
}

@Composable
private fun ToolToggle(
    icon: ImageVector,
    label: String,
    target: ThumbnailTool,
    tool: ThumbnailTool?,
    isPanelExpanded: Boolean,
    onClickTool: (ThumbnailTool) -> Unit,
) {
    val isSelected = tool == target
    ToolBarEntry(
        icon = icon,
        label = label,
        isSelected = isSelected,
        showsExpandHint = isSelected && target.hasSettingsPanel && !isPanelExpanded,
        modifier = Modifier.selectable(
            selected = isSelected,
            onClick = { onClickTool(target) },
        ),
    )
}

/**
 * 아이콘과 이름이 한 칸이다. 아이콘만으로는 어느 것이 지우개인지 읽히지 않는다.
 *
 * **누르는 것도 도드라지는 것도 칸 전체다.** 아이콘 버튼 컴포넌트를 쓰면 보이지 않는 48dp 터치
 * 상자가 아이콘과 이름 사이를 벌리는데, 칸이 그 몫을 대신 채우면 둘을 붙여 놓고도 터치 자리가
 * 좁아지지 않는다. 이름을 눌러도 골라지는 것은 덤이다.
 *
 * **아래 여백은 둥근 모서리가 이름을 깎지 않을 만큼이어야 한다.** 이름은 칸의 맨 아래에 있어서
 * 여백이 없으면 글자의 양 끝이 모서리에 잘린다.
 */
@Composable
private fun ToolBarEntry(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    /** 접힌 패널을 다시 누르면 펼친다는 표시. */
    showsExpandHint: Boolean = false,
) {
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = Modifier
            // 이름이 모두 이 폭 안에 들어가 칸이 가지런하고, 48dp 터치 하한도 이걸로 선다.
            // 하한으로 두는 것은 글꼴을 키운 기기에서 글자가 잘리는 대신 칸이 넓어지게 하려는 것이다.
            .widthIn(min = ENTRY_WIDTH_DP.dp)
            .clip(RoundedCornerShape(TOOL_BAR_CORNER_DP.dp - TOOL_BAR_INSET_DP.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .then(modifier)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                // 이름이 바로 아래 있고 칸 하나가 한 덩어리로 읽힌다.
                contentDescription = null,
                tint = contentColor,
            )
            if (showsExpandHint) {
                Icon(
                    imageVector = Icons.Rounded.ExpandLess,
                    contentDescription = "설정 펼치기",
                    // 자리를 차지하지 않게 아이콘 옆으로 밀어만 둔다. 바 높이가 바뀌면 캔버스가 움직인다.
                    modifier = Modifier
                        .offset(x = 18.dp)
                        .size(12.dp),
                    tint = contentColor,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}

/** 칸 여섯과 구분선이 폭 360dp 폰의 가로 바에 들어가는 폭이다. */
private const val ENTRY_WIDTH_DP = 52f

/** 바의 안쪽 여백. 하이라이트의 모서리를 바와 같은 중심으로 두는 데에도 쓴다. */
private const val TOOL_BAR_INSET_DP = 4f

/** 테마의 extraLarge 와 같은 값. 바와 하이라이트가 어긋나지 않게 한 자리에서 꺼내 쓴다. */
private const val TOOL_BAR_CORNER_DP = 28f

@Preview
@Composable
private fun ThumbnailToolBarPreview() {
    JellyTubeTheme {
        ThumbnailToolBar(
            tool = ThumbnailTool.Pen,
            isPanelExpanded = false,
            isVertical = false,
            onClickTool = {},
            onClickMove = {},
            onClickAddImage = {},
        )
    }
}

@Preview
@Composable
private fun ThumbnailToolBarVerticalPreview() {
    JellyTubeTheme {
        ThumbnailToolBar(
            tool = ThumbnailTool.Layer,
            isPanelExpanded = true,
            isVertical = true,
            onClickTool = {},
            onClickMove = {},
            onClickAddImage = {},
        )
    }
}
