package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailLayerBlend
import com.kintmin.presentation.designsystem.component.JellyTubeChipDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.color.DISABLED_CONTENT_ALPHA
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailSnapTracker
import com.kintmin.presentation.ui.thumbnail_edit.palette.ThumbnailColorPalette
import com.kintmin.presentation.ui.thumbnail_edit.palette.hexOf
import kotlin.math.roundToInt

/**
 * 올린 그림을 다룬다. 쌓인 순서를 보여 주고, 고른 그림의 투명도·합성·회전을 고친다.
 * 띠 맨 앞의 바탕은 맨 뒤에 깔린 색이라 늘 있고, 옮기거나 지울 수 없으며 팔레트로 고른다.
 *
 * 순서를 끌어 옮기지 않는다. 그림은 많아도 다섯 장이라 버튼이 더 빠르고, 끌기는 캔버스 제스처와
 * 다툰다.
 */
@Composable
fun ThumbnailLayerSettingsPanel(
    layers: List<ThumbnailImageLayer>,
    selectedIndex: Int?,
    images: Map<String, ImageBitmap>,
    backgroundArgb: Int,
    isBackgroundSelected: Boolean,
    recentColors: List<Int>,
    isPicking: Boolean,
    isLandscape: Boolean,
    canAddImage: Boolean,
    onSelectLayer: (Int) -> Unit,
    onSelectBackground: () -> Unit,
    onClickAddImage: () -> Unit,
    onMoveLayer: (from: Int, to: Int) -> Unit,
    onLayerChange: (ThumbnailImageLayer) -> Unit,
    onLayerSlide: (ThumbnailImageLayer) -> Unit,
    onLayerSlideFinished: () -> Unit,
    onBackgroundColorChange: (Int) -> Unit,
    onBackgroundColorFinished: () -> Unit,
    onToggleEyedropper: () -> Unit,
    onDeleteLayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                // 작은 화면에서도 패널이 캔버스를 다 덮지 않게 상한을 둔다. 팔레트는 그보다 커서 따로 둔다.
                .heightIn(max = if (isBackgroundSelected) PALETTE_MAX_HEIGHT_DP.dp else 300.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            LayerStackStrip(
                layers = layers,
                selectedIndex = selectedIndex,
                images = images,
                backgroundArgb = backgroundArgb,
                isBackgroundSelected = isBackgroundSelected,
                canAddImage = canAddImage,
                onSelectLayer = onSelectLayer,
                onSelectBackground = onSelectBackground,
                onClickAddImage = onClickAddImage,
                onMoveLayer = onMoveLayer,
            )

            if (isBackgroundSelected) {
                ThumbnailColorPalette(
                    argb = backgroundArgb,
                    recentColors = recentColors,
                    isPicking = isPicking,
                    isLandscape = isLandscape,
                    onColorChange = onBackgroundColorChange,
                    onFinished = onBackgroundColorFinished,
                    onToggleEyedropper = onToggleEyedropper,
                )
                return@Column
            }

            if (layers.isEmpty()) {
                PanelHint(text = "넣은 그림이 없습니다. '사진' 으로 올려 보세요.")
                return@Column
            }

            val layer = selectedIndex?.let { layers.getOrNull(it) }
            if (layer == null) {
                PanelHint(text = "다룰 그림을 고르세요.")
                return@Column
            }

            LabeledSlider(
                label = "투명도",
                value = layer.opacity,
                valueText = "${(layer.opacity * 100).roundToInt()}%",
                valueRange = 0f..1f,
                onValueChange = { onLayerSlide(layer.copy(opacity = it)) },
                onValueChangeFinished = onLayerSlideFinished,
            )

            val rotationSnap = remember { ThumbnailSnapTracker() }
            LabeledSlider(
                label = "회전",
                value = layer.rotationDeg,
                valueText = "${layer.rotationDeg.roundToInt()}°",
                valueRange = -180f..180f,
                onValueChange = { onLayerSlide(layer.copy(rotationDeg = rotationSnap.snapRotation(it))) },
                onValueChangeFinished = onLayerSlideFinished,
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
                        colors = JellyTubeChipDefaults.filterChipColors(),
                    )
                }
            }

            // 삭제는 반대편에 떼어 둔다 — 아직 지울 뜻을 밝히지 않은 손이 닿으면 안 된다.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { onLayerChange(layer.copy(rotationDeg = layer.rotationDeg.turnedRight())) }) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null)
                    Text(modifier = Modifier.padding(start = 8.dp), text = "90° 돌리기")
                }
                TextButton(onClick = onDeleteLayer, colors = JellyTubeButtonColors.destructiveText()) {
                    Icon(imageVector = Icons.Rounded.Delete, contentDescription = null)
                    Text(modifier = Modifier.padding(start = 8.dp), text = "삭제")
                }
            }
        }
    }
}

/**
 * 쌓인 순서와 그 순서를 바꾸는 단추. **왼쪽이 뒤, 오른쪽이 앞**이다.
 *
 * 단추를 띠와 같은 줄에 둔다 — 누르면 고른 썸네일이 바로 옆에서 옮겨 가므로 무엇이 어디로
 * 가는지 설명이 필요 없다. 띠만 스크롤하고 '사진' 과 단추는 붙어 있어, 그림이 네 장이어도 밀려나지 않는다.
 */
@Composable
private fun LayerStackStrip(
    layers: List<ThumbnailImageLayer>,
    selectedIndex: Int?,
    images: Map<String, ImageBitmap>,
    backgroundArgb: Int,
    isBackgroundSelected: Boolean,
    canAddImage: Boolean,
    onSelectLayer: (Int) -> Unit,
    onSelectBackground: () -> Unit,
    onClickAddImage: () -> Unit,
    onMoveLayer: (from: Int, to: Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val stripScroll = rememberScrollState()
        // 새 그림은 오른쪽 끝에 쌓이고 바로 골라진다. 한 프레임 기다려 늘어난 폭을 잰 뒤 그 끝을 보인다.
        LaunchedEffect(layers.size) {
            withFrameNanos { }
            stripScroll.animateScrollTo(stripScroll.maxValue)
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(stripScroll),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackgroundStackItem(
                argb = backgroundArgb,
                isSelected = isBackgroundSelected,
                onClick = onSelectBackground,
            )
            layers.forEachIndexed { index, layer ->
                LayerStackItem(
                    image = images[layer.imageFileNameWithExt],
                    isSelected = index == selectedIndex,
                    onClick = { onSelectLayer(index) },
                )
            }
        }
        AddImageStackItem(
            canAddImage = canAddImage,
            onClick = onClickAddImage,
            modifier = Modifier.padding(start = 8.dp),
        )

        IconButton(
            onClick = { selectedIndex?.let { onMoveLayer(it, it - 1) } },
            enabled = selectedIndex != null && selectedIndex > 0,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "뒤로 보내기",
            )
        }
        IconButton(
            onClick = { selectedIndex?.let { onMoveLayer(it, it + 1) } },
            enabled = selectedIndex != null && selectedIndex < layers.lastIndex,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "앞으로 보내기",
            )
        }
    }
}

/** 띠 맨 앞의 바탕. 색 칩이 곧 지금 바탕색이라 그림에 가려 안 보여도 무슨 색인지 읽힌다. */
@Composable
private fun BackgroundStackItem(
    argb: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(Color(argb))
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = MaterialTheme.shapes.small,
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = "바탕색 #${hexOf(argb)}" },
    )
}

/** 고른 것은 테두리로 드러낸다 — 작은 그림끼리는 색만으로 가려지지 않는다. */
@Composable
private fun LayerStackItem(
    image: ImageBitmap?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = MaterialTheme.shapes.small,
            )
            .clickable(onClick = onClick),
    ) {
        if (image == null) return@Box
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

/** 띠 끝, 새 그림이 쌓일 자리에서 그림을 넣는다. 상한이면 흐리게 보이지만 누를 수 있다 — 눌러야 왜 막혔는지 듣는다. */
@Composable
private fun AddImageStackItem(
    canAddImage: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.small)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.small,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .alpha(if (canAddImage) 1f else DISABLED_CONTENT_ALPHA),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.AddPhotoAlternate,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "사진",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PanelHint(text: String) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
}

private fun ThumbnailLayerBlend.label(): String = when (this) {
    ThumbnailLayerBlend.Normal -> "기본"
    ThumbnailLayerBlend.Overlay -> "오버레이"
    ThumbnailLayerBlend.Add -> "더하기"
    ThumbnailLayerBlend.Difference -> "차이"
}

/** 팔레트가 세로에서 쓰는 높이에 띠를 더한 값. 이보다 낮은 화면에서는 밀어서 본다. */
private const val PALETTE_MAX_HEIGHT_DP = 520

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
            layers = listOf(
                ThumbnailImageLayer.filling(
                    imageFileNameWithExt = "base.webp",
                    isBase = true,
                    canvasWidthPx = 512,
                    canvasHeightPx = 512,
                ),
                ThumbnailImageLayer.filling(
                    imageFileNameWithExt = "a.png",
                    isBase = false,
                    canvasWidthPx = 512,
                    canvasHeightPx = 512,
                ),
            ),
            selectedIndex = 1,
            images = emptyMap(),
            backgroundArgb = 0xFF000000.toInt(),
            isBackgroundSelected = false,
            recentColors = emptyList(),
            isPicking = false,
            isLandscape = false,
            canAddImage = true,
            onSelectLayer = {},
            onSelectBackground = {},
            onClickAddImage = {},
            onMoveLayer = { _, _ -> },
            onLayerChange = {},
            onLayerSlide = {},
            onLayerSlideFinished = {},
            onBackgroundColorChange = {},
            onBackgroundColorFinished = {},
            onToggleEyedropper = {},
            onDeleteLayer = {},
        )
    }
}

@Preview
@Composable
private fun ThumbnailLayerSettingsPanelBackgroundPreview() {
    JellyTubeTheme {
        ThumbnailLayerSettingsPanel(
            layers = emptyList(),
            selectedIndex = null,
            images = emptyMap(),
            backgroundArgb = 0xFF1E88E5.toInt(),
            isBackgroundSelected = true,
            recentColors = listOf(0xFFE53935.toInt()),
            isPicking = false,
            isLandscape = false,
            canAddImage = true,
            onSelectLayer = {},
            onSelectBackground = {},
            onClickAddImage = {},
            onMoveLayer = { _, _ -> },
            onLayerChange = {},
            onLayerSlide = {},
            onLayerSlideFinished = {},
            onBackgroundColorChange = {},
            onBackgroundColorFinished = {},
            onToggleEyedropper = {},
            onDeleteLayer = {},
        )
    }
}
