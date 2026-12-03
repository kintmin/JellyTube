package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.theme.JellyTubeTheme

/**
 * 지금 캔버스가 몇 픽셀인지. 상한에 닿으면 색과 **글자로 함께** 알린다 — 색만으로 가르면
 * 색각 이상이나 밝은 햇빛 아래에서 구분되지 않는다.
 */
@Composable
fun ThumbnailCanvasSizeLabel(
    widthPx: Int,
    heightPx: Int,
    modifier: Modifier = Modifier,
) {
    val isAtLimit = widthPx >= ThumbnailEditDocument.MAX_SIDE_PX || heightPx >= ThumbnailEditDocument.MAX_SIDE_PX
    val text = if (isAtLimit) "$widthPx × $heightPx · 최대" else "$widthPx × $heightPx"

    Surface(
        modifier = modifier.padding(8.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (isAtLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview
@Composable
private fun ThumbnailCanvasSizeLabelPreview() {
    JellyTubeTheme {
        ThumbnailCanvasSizeLabel(widthPx = 1280, heightPx = 720)
    }
}
