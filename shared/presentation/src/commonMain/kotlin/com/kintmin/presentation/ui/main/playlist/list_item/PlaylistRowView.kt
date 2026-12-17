package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.playlist.rule.PlaylistTextLimit
import com.kintmin.presentation.component.artwork.artworkAccentFallback
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState

private val ROW_HEIGHT = 72.dp
private val ARTWORK_WIDTH = 112.dp

// 표지가 다 사라지는 끝에서 시작한다. 앞당기면 녹아드는 그림 위에서 글자 대비가 무너진다.
private val TEXT_START = ARTWORK_WIDTH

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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .clickable(onClick = onClick),
    ) {
        PlaylistFadedArtworkView(
            modifier = Modifier
                .width(ARTWORK_WIDTH)
                .fillMaxHeight(),
            imageFileFullPath = data.imageFileFullPath,
            isNowPlaying = isNowPlaying,
            isPlaying = isPlaying,
            accentColor = accentColor,
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = TEXT_START, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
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
