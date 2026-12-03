package com.kintmin.presentation.ui.thumbnail_edit.palette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.thumbnailCursorCore
import com.kintmin.presentation.theme.thumbnailCursorEdge

/**
 * 현재색, 최근 색, 스포이드를 한 줄에 둔다. 칩 여섯 개가 폭 264dp 부터 맞는다.
 *
 * [onClickCurrent] 가 있으면 현재색이 팔레트를 여는 단추가 된다. 없으면 그냥 지금 색을 보여 준다.
 */
@Composable
internal fun ThumbnailColorStrip(
    argb: Int,
    recentColors: List<Int>,
    isPicking: Boolean,
    onClickRecent: (Int) -> Unit,
    onToggleEyedropper: () -> Unit,
    modifier: Modifier = Modifier,
    onClickCurrent: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CurrentSwatch(argb = argb, onClick = onClickCurrent)

        repeat(THUMBNAIL_RECENT_COLOR_COUNT) { index ->
            val color = recentColors.getOrNull(index)
            if (color == null) EmptySlot() else RecentSwatch(argb = color, onClick = { onClickRecent(color) })
        }

        // 켜졌을 때만 칠한다. 꺼진 채로 칠해 두면 도구 바의 '선택됨' 과 같은 색이라 늘 켜진 것으로 읽힌다.
        IconToggleButton(
            checked = isPicking,
            onCheckedChange = { onToggleEyedropper() },
            modifier = Modifier.size(SLOT_DP.dp),
            colors = IconButtonDefaults.iconToggleButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        ) {
            Icon(imageVector = Icons.Rounded.Colorize, contentDescription = "스포이드")
        }
    }
}

/** 고른 색이라는 것은 두꺼운 테두리로도 드러낸다 — 색만으로는 비슷한 색끼리 가려지지 않는다. */
@Composable
private fun CurrentSwatch(argb: Int, onClick: (() -> Unit)?) {
    val color = Color(argb)
    Box(
        modifier = Modifier
            .size(SLOT_DP.dp)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics { contentDescription = "현재 색 #${hexOf(argb)}" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(SWATCH_DP.dp)
                .clip(CircleShape)
                .background(color)
                .border(width = 3.dp, color = MaterialTheme.colorScheme.onSurfaceVariant, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (onClick != null) {
                // 어떤 색 위에서도 읽히게 밝기에 맞춰 흰색이나 검정을 쓴다.
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "팔레트 열기",
                    tint = if (color.luminance() > 0.5f) thumbnailCursorEdge else thumbnailCursorCore,
                )
            }
        }
    }
}

@Composable
private fun RecentSwatch(argb: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(SLOT_DP.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "최근 색 #${hexOf(argb)}" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(SWATCH_DP.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(width = 1.dp, color = MaterialTheme.colorScheme.onSurfaceVariant, shape = CircleShape),
        )
    }
}

/** 아직 쓴 색이 없는 자리. 칸이 있다는 것을 보여 줘야 쓰면 채워진다는 것이 읽힌다. */
@Composable
private fun EmptySlot() {
    Box(modifier = Modifier.size(SLOT_DP.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(SWATCH_DP.dp)
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = CircleShape),
        )
    }
}

/** 손가락이 닿는 칸. 눈에 보이는 원은 [SWATCH_DP] 라 이웃과 닿아도 눈에는 간격이 있다. */
private const val SLOT_DP = 44
private const val SWATCH_DP = 30

@Preview
@Composable
private fun ThumbnailColorStripPreview() {
    JellyTubeTheme {
        ThumbnailColorStrip(
            argb = 0xFF1E88E5.toInt(),
            recentColors = listOf(0xFFE53935.toInt(), 0xFFFDD835.toInt()),
            isPicking = false,
            onClickRecent = {},
            onToggleEyedropper = {},
            onClickCurrent = {},
        )
    }
}
