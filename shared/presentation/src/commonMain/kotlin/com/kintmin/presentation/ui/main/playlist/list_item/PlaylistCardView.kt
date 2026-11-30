package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.domain.playlist.PlaylistTextLimit
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.artworkAccentFallback
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState

/** 격자 한 칸. [menu] 는 받은 Modifier 크기의 터치 영역을 갖는 더보기 버튼이다. */
@Composable
fun PlaylistCardView(
    modifier: Modifier,
    data: PlaylistItemUiState,
    isNowPlaying: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    menu: @Composable (Modifier) -> Unit,
) {
    // 카드 틀을 두르지 않는다. 설정 화면처럼 배경 위에 그대로 올린다.
    // 안쪽 패딩은 남긴다 — 셀을 꽉 채우면 ink 가 가장자리까지 번져 옆 칸과 붙어 보인다.
    Column(
        modifier = modifier
            // clip 이 없으면 ink 가 각진 사각형으로 번진다. Card 가 하던 일을 여기서 한다.
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        PlaylistItemArtworkView(
            imageFileFullPath = data.imageFileFullPath,
            isNowPlaying = isNowPlaying,
            isPlaying = isPlaying,
            accentColor = accentColor,
        )
        Text(
            modifier = Modifier.padding(top = 8.dp),
            text = data.name,
            style = MaterialTheme.typography.titleSmall,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlaylistSummaryView(modifier = Modifier.weight(1f), data = data)
            // 줄 높이를 차지하지 않고 48dp 터치 영역은 그 밖으로 넘친다. 높이를 잡으면 요약 줄이 부풀어 제목과 벌어진다.
            Box(modifier = Modifier.width(24.dp).height(0.dp)) {
                menu(Modifier.requiredSize(48.dp))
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
                onClick = {},
                menu = {},
            )
            PlaylistCardView(
                modifier = Modifier.width(120.dp),
                data = PlaylistItemUiState.getMock().copy(name = "드라이브"),
                isNowPlaying = false,
                isPlaying = false,
                accentColor = artworkAccentFallback,
                onClick = {},
                menu = {},
            )
        }
    }
}
