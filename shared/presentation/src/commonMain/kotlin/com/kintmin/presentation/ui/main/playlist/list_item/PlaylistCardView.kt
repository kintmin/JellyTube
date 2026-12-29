package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.kintmin.domain.playlist.rule.PlaylistTextLimit
import com.kintmin.presentation.component.artwork.artworkAccentFallback
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState

private val MENU_TOUCH_SIZE = 48.dp
private val COMPACT_MENU_OFFSET = 4.dp

/** 격자 한 칸. [isCompact] 는 작은 격자다. [menu] 는 받은 Modifier 크기의 터치 영역을 갖는 더보기 버튼이다. */
@Composable
fun PlaylistCardView(
    modifier: Modifier,
    data: PlaylistItemUiState,
    isNowPlaying: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    isCompact: Boolean,
    onClick: () -> Unit,
    menu: @Composable (Modifier) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentPadding = if (isCompact) 6.dp else 12.dp

    // 카드 틀을 두르지 않는다. 설정 화면처럼 배경 위에 그대로 올린다.
    // 안쪽 패딩은 남긴다 — 셀을 꽉 채우면 ink 가 가장자리까지 번져 옆 칸과 붙어 보인다.
    Box(
        modifier = modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        // ink 만 자른다. 내용까지 자르면 여백이 좁을 때 칸 밖으로 넘치는 ⋮ 눌림 원과 재생 중 빛이 잘린다.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(MaterialTheme.shapes.medium)
                .indication(interactionSource, LocalIndication.current),
        )
        Column(modifier = Modifier.padding(contentPadding)) {
            PlaylistItemArtworkView(
                imageFileFullPath = data.imageFileFullPath,
                isNowPlaying = isNowPlaying,
                isPlaying = isPlaying,
                accentColor = accentColor,
            )
            Text(
                modifier = Modifier.padding(top = 8.dp),
                text = data.name,
                style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlaylistSummaryView(
                    modifier = Modifier.weight(1f),
                    data = data,
                    fontSize = if (isCompact) MaterialTheme.typography.labelSmall.fontSize else TextUnit.Unspecified,
                )
                // 줄 높이를 차지하지 않고 48dp 터치 영역은 그 밖으로 넘친다. 높이를 잡으면 요약 줄이 부풀어 제목과 벌어진다.
                // 옆으로 넘치는 폭은 여백까지다. 더 넘치면 옆 칸이 그 자리의 터치를 먹는다.
                // 작은 격자만 눌림 원(40dp)이 칸 끝에 닿는 데까지 더 민다.
                Box(modifier = Modifier.width(MENU_TOUCH_SIZE - contentPadding * 2).height(0.dp)) {
                    menu(Modifier.offset(x = if (isCompact) COMPACT_MENU_OFFSET else 0.dp).requiredSize(MENU_TOUCH_SIZE))
                }
            }
        }
    }
}

@Preview
@Composable
fun PlaylistCardPreview() {
    JellyTubeTheme {
        PlaylistCardView(
            modifier = Modifier.width(180.dp),
            data = PlaylistItemUiState.getMock().copy(isDownloadTarget = true),
            isNowPlaying = true,
            isPlaying = true,
            accentColor = artworkAccentFallback,
            isCompact = false,
            onClick = {},
            menu = {},
        )
    }
}

/** 상한까지 쓴 한글 제목은 두 줄에서 말줄임된다. 전부 보이는 자리는 상세 화면이다. 짧은 제목 칸과는 높이가 다르다. */
@Preview
@Composable
fun PlaylistCardLongNamePreview() {
    JellyTubeTheme {
        Row {
            PlaylistCardView(
                modifier = Modifier.width(180.dp),
                data = PlaylistItemUiState.getMock().copy(name = "가".repeat(PlaylistTextLimit.MAX_TITLE_LENGTH)),
                isNowPlaying = false,
                isPlaying = false,
                accentColor = artworkAccentFallback,
                isCompact = false,
                onClick = {},
                menu = {},
            )
            PlaylistCardView(
                modifier = Modifier.width(120.dp),
                data = PlaylistItemUiState.getMock().copy(name = "드라이브"),
                isNowPlaying = false,
                isPlaying = false,
                accentColor = artworkAccentFallback,
                isCompact = true,
                onClick = {},
                menu = {},
            )
        }
    }
}
