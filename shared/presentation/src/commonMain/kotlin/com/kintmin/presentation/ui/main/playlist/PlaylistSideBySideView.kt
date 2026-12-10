package com.kintmin.presentation.ui.main.playlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.app_setting.model.PlaylistViewMode
import com.kintmin.presentation.theme.JellyTubeTheme

/** "내 플레이리스트" 머리말의 제목과 동작 셋이 한 줄에 들어가는 폭. */
private val SIDE_COLUMN_WIDTH = 320.dp

/** 가로 화면. 왼쪽 기둥에 제목줄과 라이브러리를 세우고, 오른쪽 단은 카드에 높이를 다 준다. */
@Composable
fun PlaylistSideBySideView(
    modifier: Modifier,
    viewMode: PlaylistViewMode,
    isLoaded: Boolean,
    titleBar: @Composable () -> Unit,
    playerBar: @Composable () -> Unit,
    sideContent: @Composable ColumnScope.() -> Unit,
    gridContent: LazyGridScope.() -> Unit,
) {
    Row(modifier = modifier) {
        Column(
            modifier = Modifier
                .width(SIDE_COLUMN_WIDTH)
                .fillMaxHeight(),
        ) {
            titleBar()
            if (isLoaded) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    content = sideContent,
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            LazyVerticalGrid(
                modifier = Modifier.weight(1f),
                columns = viewMode.sideBySideColumns,
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                if (!isLoaded) return@LazyVerticalGrid
                gridContent()
            }
            playerBar()
        }
    }
}

@Preview
@Composable
fun PlaylistSideBySidePreview() {
    JellyTubeTheme {
        PlaylistView(
            modifier = Modifier.fillMaxSize(),
            PlaylistItemUiState.getMockList(),
            viewMode = PlaylistViewMode.GRID,
            nowPlayingPlaylistId = 1,
            isPlaybackPlaying = true,
            nowPlayingImageFileFullPath = null,
            sendIntent = {},
            isSideBySide = true,
        )
    }
}
