package com.kintmin.presentation.ui.playlist_detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.topAppBarHeight
import com.kintmin.presentation.ui.common.BackNavigationIconButton

/** 머리말의 버튼 줄(추가·편집·모두 재생)이 줄을 넘기지 않는 폭. */
private val SIDE_COLUMN_WIDTH = 360.dp

/** 가로 화면. 머리말을 왼쪽 기둥에 세워 두고, 곡 목록은 오른쪽 단에서 따로 스크롤한다. */
@Composable
fun PlaylistDetailSideBySideView(
    modifier: Modifier,
    navigateToBack: () -> Unit,
    searchToggle: @Composable () -> Unit,
    header: @Composable () -> Unit,
    playerBar: @Composable () -> Unit,
    list: @Composable BoxScope.() -> Unit,
) {
    Row(modifier = modifier) {
        Column(
            modifier = Modifier
                .width(SIDE_COLUMN_WIDTH)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topAppBarHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackNavigationIconButton(onClick = navigateToBack)
                Spacer(modifier = Modifier.weight(1f))
                searchToggle()
            }
            header()
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Box(modifier = Modifier.weight(1f), content = list)
            playerBar()
        }
    }
}

@Preview
@Composable
fun PlaylistDetailSideBySidePreview() {
    JellyTubeTheme {
        PlaylistDetailSideBySideView(
            modifier = Modifier.fillMaxSize(),
            navigateToBack = {},
            searchToggle = {},
            header = { Text(text = "머리말", modifier = Modifier.height(240.dp)) },
            playerBar = { Text(text = "재생바", modifier = Modifier.height(64.dp)) },
            list = { Text(text = "곡 목록") },
        )
    }
}
