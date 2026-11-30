package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.playlist.PlaylistTextLimit
import com.kintmin.presentation.animation.NowPlayingBars
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.artworkAccentFallback
import com.kintmin.presentation.theme.overlayScrimStrong
import com.kintmin.presentation.ui.common.AudioArtwork
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState

/** 리스트 보기의 한 줄. [menu] 는 더보기 버튼이다. */
@Composable
fun PlaylistRowView(
    modifier: Modifier,
    data: PlaylistItemUiState,
    isNowPlaying: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    menu: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            // ink 는 가장자리까지, 내용만 안쪽으로. 라이브러리 행과 같다.
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AudioArtwork(
            imageFileFullPath = data.imageFileFullPath,
            modifier = Modifier
                .size(48.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surface),
            placeholderIconSize = 20.dp,
        ) {
            if (!isNowPlaying) return@AudioArtwork
            // 그림이 작아 모서리 배지는 그림을 거의 덮는다. 곡 목록처럼 그림 전체에 scrim 을 깔고 세운다.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(overlayScrimStrong),
            )
            NowPlayingBars(
                modifier = Modifier
                    .matchParentSize()
                    .padding(10.dp)
                    // 기둥은 Canvas 라 스크린리더에 아무것도 남기지 않는다.
                    .semantics { contentDescription = if (isPlaying) "재생 중" else "일시정지" },
                isPlaying = isPlaying,
                color = accentColor,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = data.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PlaylistSummaryView(modifier = Modifier, data = data)
        }
        menu(Modifier)
    }
}

@Preview
@Composable
fun PlaylistRowPreview() {
    JellyTubeTheme {
        Column {
            PlaylistRowView(
                modifier = Modifier,
                data = PlaylistItemUiState.getMock().copy(isDownloadTarget = true),
                isNowPlaying = true,
                isPlaying = true,
                accentColor = artworkAccentFallback,
                onClick = {},
                menu = {},
            )
            PlaylistRowView(
                modifier = Modifier,
                data = PlaylistItemUiState.getMock(id = 2).copy(name = "가".repeat(PlaylistTextLimit.MAX_TITLE_LENGTH)),
                isNowPlaying = false,
                isPlaying = false,
                accentColor = artworkAccentFallback,
                onClick = {},
                menu = {},
            )
        }
    }
}
