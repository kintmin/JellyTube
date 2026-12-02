package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.theme.JellyTubeTheme

/**
 * 편집 캔버스. 문서를 비트맵으로 구워 두고 그 한 장만 그린다 — 획이 늘어도 프레임마다 다시
 * 그리지 않는다.
 *
 * 저장할 때와 **같은 함수**로 굽기 때문에 보이는 것이 곧 저장되는 것이다.
 */
@Composable
fun ThumbnailCanvasView(
    document: ThumbnailEditDocument,
    images: Map<String, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    val baked = remember(document, images) {
        renderThumbnailDocument(document = document, images = images)
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = baked,
            contentDescription = "편집 중인 썸네일",
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentScale = ContentScale.Fit,
            // 도트 단위로 다루는 그림이라 보간하면 경계가 흐려진다.
            filterQuality = FilterQuality.None,
        )
    }
}

@Preview
@Composable
private fun ThumbnailCanvasPreview() {
    JellyTubeTheme {
        ThumbnailCanvasView(
            document = ThumbnailEditDocument.empty(),
            images = emptyMap(),
            modifier = Modifier.fillMaxSize(),
        )
    }
}
