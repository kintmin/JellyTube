package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize

/**
 * 편집 캔버스를 어느 배율로 어디를 보고 있는지. **문서 좌표계는 고정**이고 이 값만 바뀐다 —
 * 그래서 화면과 저장이 같은 좌표를 쓴다.
 */
@Stable
class ThumbnailViewportState {

    var containerSize by mutableStateOf(IntSize.Zero)
        internal set

    var documentSize by mutableStateOf(IntSize.Zero)
        internal set

    var scale by mutableFloatStateOf(1f)
        private set

    var offset by mutableStateOf(Offset.Zero)
        private set

    private var lastLayoutKey: String? = null

    /** 캔버스 전체가 보이는 배율. */
    val fitScale: Float get() = fitScale(container = containerSize, document = documentSize)

    /**
     * 더 줄일 수 없는 배율. 전체 맞춤의 절반이다.
     *
     * "지금 놓인 것의 두 배" 로 두면 요소를 끄는 동안 기준이 함께 움직여 그림이 튄다. 캔버스를
     * 기준으로 고정하면 여백이 늘 같은 만큼 남는다.
     */
    val minScale: Float get() = fitScale / 2f

    fun onLayout(containerSize: IntSize, documentSize: IntSize) {
        this.containerSize = containerSize
        this.documentSize = documentSize

        val key = "${containerSize.width}x${containerSize.height}|${documentSize.width}x${documentSize.height}"
        if (key == lastLayoutKey || containerSize.width == 0 || documentSize.width == 0) return
        lastLayoutKey = key
        fitToContainer()
    }

    /** 전체가 보이게 맞춘다. 요소를 멀리 보내 길을 잃었을 때 돌아오는 길이기도 하다. */
    fun fitToContainer() {
        scale = fitScale
        offset = centeredOffset(scale = scale, container = containerSize, document = documentSize)
    }

    fun transform(centroid: Offset, pan: Offset, zoom: Float) {
        val newScale = (scale * zoom).coerceIn(minScale, MAX_SCALE)
        val delta = newScale / scale
        val raw = Offset(
            x = centroid.x - (centroid.x - offset.x) * delta + pan.x,
            y = centroid.y - (centroid.y - offset.y) * delta + pan.y,
        )
        scale = newScale
        offset = clampOffset(offset = raw, scale = newScale, container = containerSize, document = documentSize)
    }

    /** 화면 위의 자리를 문서 좌표로 옮긴다. 펜과 지우개가 이 변환을 쓴다. */
    fun toDocument(position: Offset): Offset = Offset(
        x = (position.x - offset.x) / scale,
        y = (position.y - offset.y) / scale,
    )

    companion object {

        /** 문서 한 점이 화면에서 이만큼 커진다. 도트 단위로 다듬을 수 있는 한계다. */
        const val MAX_SCALE = 32f

        /** 캔버스가 컨테이너에 꽉 차지 않게 두는 여백 비율. 가장자리를 잡기 쉬우라고 둔다. */
        private const val FIT_MARGIN_RATIO = 0.92f

        fun fitScale(container: IntSize, document: IntSize): Float {
            if (container.width == 0 || container.height == 0) return 1f
            if (document.width == 0 || document.height == 0) return 1f
            val horizontal = container.width.toFloat() / document.width
            val vertical = container.height.toFloat() / document.height
            return minOf(horizontal, vertical) * FIT_MARGIN_RATIO
        }

        fun centeredOffset(scale: Float, container: IntSize, document: IntSize) = Offset(
            x = (container.width - document.width * scale) / 2f,
            y = (container.height - document.height * scale) / 2f,
        )

        /**
         * 캔버스가 컨테이너보다 작으면 가운데에 두고, 크면 가장자리 밖으로 나가지 않게 막는다.
         * 작을 때도 끌 수 있게 두면 빈 바닥만 보이는 자리로 가 버린다.
         */
        fun clampOffset(offset: Offset, scale: Float, container: IntSize, document: IntSize): Offset {
            val scaledWidth = document.width * scale
            val scaledHeight = document.height * scale
            val centered = centeredOffset(scale = scale, container = container, document = document)
            return Offset(
                x = if (scaledWidth <= container.width) {
                    centered.x
                } else {
                    offset.x.coerceIn(container.width - scaledWidth, 0f)
                },
                y = if (scaledHeight <= container.height) {
                    centered.y
                } else {
                    offset.y.coerceIn(container.height - scaledHeight, 0f)
                },
            )
        }
    }
}

@Composable
fun rememberThumbnailViewportState(): ThumbnailViewportState = remember { ThumbnailViewportState() }
