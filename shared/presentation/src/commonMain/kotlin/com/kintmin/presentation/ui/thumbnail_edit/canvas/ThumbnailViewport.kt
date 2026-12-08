package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize

/**
 * 편집 캔버스를 어느 배율로 어디를 보고 있는지. **문서 좌표계는 고정**이고 이 값만 바뀐다 —
 * 그래서 화면과 저장이 같은 좌표를 쓴다.
 */
@Stable
class ThumbnailViewportState {

    var containerSize by mutableStateOf(IntSize.Zero)
        private set

    var documentSize by mutableStateOf(IntSize.Zero)
        private set

    private var insetLeftPx by mutableFloatStateOf(0f)
    private var insetTopPx by mutableFloatStateOf(0f)
    private var insetRightPx by mutableFloatStateOf(0f)
    private var insetBottomPx by mutableFloatStateOf(0f)

    var scale by mutableFloatStateOf(1f)
        private set

    var offset by mutableStateOf(Offset.Zero)
        private set

    private var lastLayoutKey: String? = null

    /** 세로 배치인지. 화면이 정한 배치를 따른다 — 캔버스 자리의 비율로 따로 판정하면 둘이 어긋난다. */
    var isPortrait: Boolean = false

    /**
     * 늘 떠 있는 조작부를 뺀 자리. **맞춤과 이동의 기준이 이것이다** — 컨테이너로 맞추면 캔버스
     * 아래쪽이 도구 바에 깔린 채로 시작한다.
     *
     * 도구 설정 패널은 여기 들어가지 않는다. 열릴 때마다 캔버스가 줄면 편집할 자리가 좁아진다 —
     * 그 자리는 밀어 올려서 본다.
     */
    val visibleRect: Rect
        get() = Rect(
            left = insetLeftPx,
            top = insetTopPx,
            right = (containerSize.width - insetRightPx).coerceAtLeast(insetLeftPx + 1f),
            bottom = (containerSize.height - insetBottomPx).coerceAtLeast(insetTopPx + 1f),
        )

    /** 캔버스 전체가 보이는 배율. */
    val fitScale: Float get() = fitScale(visible = visibleRect, document = documentSize)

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
        fitIfLayoutChanged()
    }

    /**
     * 늘 떠 있는 조작부가 가장자리를 덮는 길이. 도구를 고를 때마다 바뀌는 패널은 넣지 않는다 —
     * 넣으면 패널이 열릴 때마다 캔버스가 줄며 화면이 흔들린다.
     */
    fun setInsets(leftPx: Float, topPx: Float, rightPx: Float, bottomPx: Float) {
        if (insetLeftPx == leftPx && insetTopPx == topPx && insetRightPx == rightPx && insetBottomPx == bottomPx) {
            return
        }
        insetLeftPx = leftPx
        insetTopPx = topPx
        insetRightPx = rightPx
        insetBottomPx = bottomPx
        fitIfLayoutChanged()
    }

    /** 전체가 보이게 맞춘다. 두 번 누르기가 이것을 부른다 — 길을 잃었을 때 돌아오는 길이다. */
    fun fitToVisibleArea() {
        scale = fitScale
        offset = centeredOffset(scale = scale, visible = visibleRect, document = documentSize)
    }

    fun transform(centroid: Offset, pan: Offset, zoom: Float) {
        val newScale = (scale * zoom).coerceIn(minScale, MAX_SCALE)
        val delta = newScale / scale
        val raw = Offset(
            x = centroid.x - (centroid.x - offset.x) * delta + pan.x,
            y = centroid.y - (centroid.y - offset.y) * delta + pan.y,
        )
        scale = newScale
        offset = clampOffset(
            offset = raw,
            scale = newScale,
            visible = visibleRect,
            document = documentSize,
            canReachEnds = isPortrait,
        )
    }

    /** 화면 위의 자리를 문서 좌표로 옮긴다. 펜과 지우개가 이 변환을 쓴다. */
    fun toDocument(position: Offset): Offset = Offset(
        x = (position.x - offset.x) / scale,
        y = (position.y - offset.y) / scale,
    )

    private fun fitIfLayoutChanged() {
        val key = "${containerSize.width}x${containerSize.height}|" +
            "${documentSize.width}x${documentSize.height}|$insetLeftPx,$insetTopPx,$insetRightPx,$insetBottomPx"
        if (key == lastLayoutKey || containerSize.width == 0 || documentSize.width == 0) return
        lastLayoutKey = key
        fitToVisibleArea()
    }

    companion object {

        /** 문서 한 점이 화면에서 이만큼 커진다. 도트 단위로 다듬을 수 있는 한계다. */
        const val MAX_SCALE = 32f

        /** 위아래 끝까지 밀어도 보이는 영역 가장자리에 남는 캔버스 띠의 비율. 돌아올 손잡이다. */
        private const val PEEK_RATIO = 0.1f

        /** 캔버스가 보이는 자리에 꽉 차지 않게 두는 여백 비율. 가장자리를 잡기 쉬우라고 둔다. */
        private const val FIT_MARGIN_RATIO = 0.92f

        fun fitScale(visible: Rect, document: IntSize): Float {
            if (visible.width <= 0f || visible.height <= 0f) return 1f
            if (document.width == 0 || document.height == 0) return 1f
            val horizontal = visible.width / document.width
            val vertical = visible.height / document.height
            return minOf(horizontal, vertical) * FIT_MARGIN_RATIO
        }

        fun centeredOffset(scale: Float, visible: Rect, document: IntSize) = Offset(
            x = visible.left + (visible.width - document.width * scale) / 2f,
            y = visible.top + (visible.height - document.height * scale) / 2f,
        )

        /**
         * **캔버스의 어느 점이든 보이는 영역의 가운데로 올 수 있다.** 그래서 조작부에 깔린
         * 가장자리도 끌어와 다룰 수 있다.
         *
         * 그 이상은 막는다. 캔버스를 화면 밖으로 완전히 밀어내면 두 번 누르기 말고는 돌아올
         * 길이 없다.
         *
         * [canReachEnds] 이면 위아래로는 보이는 영역의 반대쪽 끝까지 민다. 세로에서는 도구 설정 패널이
         * 아래 절반 가까이를 덮어 가운데까지로는 그 위에서 다룰 수 없다. 한쪽만 넓히면 위로 미는
         * 만큼 아래로는 밀리지 않는다.
         */
        fun clampOffset(offset: Offset, scale: Float, visible: Rect, document: IntSize, canReachEnds: Boolean): Offset {
            val scaledWidth = document.width * scale
            val scaledHeight = document.height * scale
            val center = visible.center
            val peek = visible.height * PEEK_RATIO
            val topReach = if (canReachEnds) visible.top + peek else center.y
            val bottomReach = if (canReachEnds) visible.bottom - peek else center.y
            return Offset(
                x = offset.x.coerceIn(center.x - scaledWidth, center.x),
                y = offset.y.coerceIn(topReach - scaledHeight, bottomReach),
            )
        }
    }
}

@Composable
fun rememberThumbnailViewportState(): ThumbnailViewportState = remember { ThumbnailViewportState() }
