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
import com.kintmin.presentation.designsystem.component.top_app_bar.BackNavigationIconButton
import com.kintmin.presentation.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.layout.SideColumnWidth

/** 가로 화면. 표지와 이름을 왼쪽 기둥에 세우고, 재생 조작은 곡 목록 위에 고정한다. */
@Composable
fun PlaylistDetailSideBySideView(
    modifier: Modifier,
    navigateToBack: () -> Unit,
    searchToggle: @Composable () -> Unit,
    header: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    playerBar: @Composable () -> Unit,
    list: @Composable BoxScope.() -> Unit,
) {
    Row(modifier = modifier) {
        Column(
            modifier = Modifier
                .width(SideColumnWidth)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceDim)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(JellyTubeTopAppBarDefaults.height),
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
            controls()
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
            controls = { Text(text = "재생 조작", modifier = Modifier.height(56.dp)) },
            playerBar = { Text(text = "재생바", modifier = Modifier.height(64.dp)) },
            list = { Text(text = "곡 목록") },
        )
    }
}
