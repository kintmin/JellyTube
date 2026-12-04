package com.kintmin.presentation.ui.fullscreen.chrome

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.BackNavigationIconButton

/** 조작부가 떠 있을 때의 위쪽 버튼. 뒤로가기는 썸네일 편집의 가로 배치처럼 왼쪽 위 둥근 판 위에 둔다. */
@Composable
fun FullscreenChromeView(
    onClickBack: () -> Unit,
    onClickEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        FloatingChrome(modifier = Modifier.align(Alignment.TopStart)) {
            BackNavigationIconButton(onClick = onClickBack)
        }
        FloatingChrome(modifier = Modifier.align(Alignment.TopEnd)) {
            TextButton(onClick = onClickEdit) { Text(text = "배치 편집") }
        }
    }
}

/** 표지 위에 뜬 조작부. 임의의 그림 위에서도 대비가 지켜지게 판을 깐다. */
@Composable
internal fun FloatingChrome(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier.padding(8.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

@Preview
@Composable
private fun FullscreenChromeViewPreview() {
    JellyTubeTheme {
        FullscreenChromeView(onClickBack = {}, onClickEdit = {})
    }
}
