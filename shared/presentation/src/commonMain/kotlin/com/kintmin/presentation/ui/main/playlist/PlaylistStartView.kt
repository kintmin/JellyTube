package com.kintmin.presentation.ui.main.playlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeButtonColors
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.EmptyStateView

// 백업 배너를 대신한다. 다시 설치한 사람이 되돌릴 길은 여기 보조 버튼이 잇는다.
@Composable
fun PlaylistStartView(
    modifier: Modifier,
    onClickDownload: () -> Unit,
    onClickRestore: () -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyStateView(
            icon = Icons.Rounded.LibraryMusic,
            title = "아직 담긴 곡이 없습니다",
            description = "유튜브에서 받거나, 가져오기 탭에서 기기의 파일을 가져올 수 있습니다",
            actionText = "유튜브에서 곡 받기",
            onClickAction = onClickDownload,
        )
        TextButton(
            modifier = Modifier.padding(top = 8.dp),
            colors = JellyTubeButtonColors.text(),
            onClick = onClickRestore,
        ) {
            Text(text = "전에 백업해 둔 곡 되돌리기")
        }
    }
}

@Preview
@Composable
fun PlaylistStartPreview() {
    JellyTubeTheme {
        PlaylistStartView(
            modifier = Modifier.fillMaxSize(),
            onClickDownload = {},
            onClickRestore = {},
        )
    }
}
