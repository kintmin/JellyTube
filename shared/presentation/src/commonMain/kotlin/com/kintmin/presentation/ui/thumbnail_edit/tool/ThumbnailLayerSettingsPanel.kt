package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailLayerBlend
import com.kintmin.presentation.theme.JellyTubeTheme
import kotlin.math.roundToInt

/** 고른 그림의 투명도·합성·회전·잘라내기. 고른 것이 없으면 고르라고 알린다. */
@Composable
fun ThumbnailLayerSettingsPanel(
    layer: ThumbnailImageLayer?,
    onLayerChange: (ThumbnailImageLayer) -> Unit,
    onDeleteLayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
    ) {
        if (layer == null) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                text = "캔버스에서 그림을 눌러 고르세요.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            return@Surface
        }

        Column(
            modifier = Modifier
                // 설정이 많아 작은 화면에서는 캔버스를 다 덮는다. 패널 안에서 스크롤한다.
                .heightIn(max = 260.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            LabeledSlider(
                label = "투명도",
                value = layer.opacity,
                valueText = "${(layer.opacity * 100).roundToInt()}%",
                valueRange = 0f..1f,
                onValueChange = { onLayerChange(layer.copy(opacity = it)) },
            )
            LabeledSlider(
                label = "회전",
                value = layer.rotationDeg,
                valueText = "${layer.rotationDeg.roundToInt()}°",
                valueRange = -180f..180f,
                onValueChange = { onLayerChange(layer.copy(rotationDeg = it)) },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThumbnailLayerBlend.entries.forEach { blend ->
                    FilterChip(
                        selected = layer.blend == blend,
                        onClick = { onLayerChange(layer.copy(blend = blend)) },
                        label = { Text(text = blend.label()) },
                    )
                }
            }

            CropSliders(layer = layer, onLayerChange = onLayerChange)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { onLayerChange(layer.copy(rotationDeg = layer.rotationDeg.turnedRight())) }) {
                    Icon(imageVector = Icons.Rounded.Rotate90DegreesCw, contentDescription = null)
                    Text(modifier = Modifier.padding(start = 8.dp), text = "90° 돌리기")
                }
                TextButton(onClick = onDeleteLayer) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        modifier = Modifier.padding(start = 8.dp),
                        text = "그림 빼기",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

/** 원본에서 쓸 구간. 네 변을 따로 줄인다 — 비율이 아니라 원본 기준이라 크기를 바꿔도 그대로다. */
@Composable
private fun CropSliders(
    layer: ThumbnailImageLayer,
    onLayerChange: (ThumbnailImageLayer) -> Unit,
) {
    val crop = layer.srcCrop
    LabeledSlider(
        label = "왼쪽 자르기",
        value = crop.left,
        valueText = "${(crop.left * 100).roundToInt()}%",
        valueRange = 0f..(crop.right - MIN_CROP_RATIO),
        onValueChange = { onLayerChange(layer.copy(srcCrop = crop.copy(left = it))) },
    )
    LabeledSlider(
        label = "위 자르기",
        value = crop.top,
        valueText = "${(crop.top * 100).roundToInt()}%",
        valueRange = 0f..(crop.bottom - MIN_CROP_RATIO),
        onValueChange = { onLayerChange(layer.copy(srcCrop = crop.copy(top = it))) },
    )
    LabeledSlider(
        label = "오른쪽 자르기",
        value = 1f - crop.right,
        valueText = "${((1f - crop.right) * 100).roundToInt()}%",
        valueRange = 0f..(1f - crop.left - MIN_CROP_RATIO),
        onValueChange = { onLayerChange(layer.copy(srcCrop = crop.copy(right = 1f - it))) },
    )
    LabeledSlider(
        label = "아래 자르기",
        value = 1f - crop.bottom,
        valueText = "${((1f - crop.bottom) * 100).roundToInt()}%",
        valueRange = 0f..(1f - crop.top - MIN_CROP_RATIO),
        onValueChange = { onLayerChange(layer.copy(srcCrop = crop.copy(bottom = 1f - it))) },
    )
}

/** 네 변을 모두 잘라 아무것도 남지 않는 것을 막는다. */
private const val MIN_CROP_RATIO = 0.05f

private fun ThumbnailLayerBlend.label(): String = when (this) {
    ThumbnailLayerBlend.Normal -> "기본"
    ThumbnailLayerBlend.Overlay -> "오버레이"
    ThumbnailLayerBlend.Add -> "더하기"
    ThumbnailLayerBlend.Difference -> "차이"
}

/** -180~180 범위 안에서 오른쪽으로 90도. */
private fun Float.turnedRight(): Float {
    val turned = this + 90f
    return if (turned > 180f) turned - 360f else turned
}

@Preview
@Composable
private fun ThumbnailLayerSettingsPanelPreview() {
    JellyTubeTheme {
        ThumbnailLayerSettingsPanel(
            layer = ThumbnailImageLayer.filling(
                imageFileNameWithExt = "a.png",
                isBase = false,
                canvasWidthPx = 512,
                canvasHeightPx = 512,
            ),
            onLayerChange = {},
            onDeleteLayer = {},
        )
    }
}
