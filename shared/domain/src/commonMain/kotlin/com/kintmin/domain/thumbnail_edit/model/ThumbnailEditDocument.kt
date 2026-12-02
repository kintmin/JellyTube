package com.kintmin.domain.thumbnail_edit.model

import kotlin.math.roundToInt

/**
 * 썸네일 편집 문서. 픽셀이 아니라 **무엇을 어떤 순서로 했는지**를 담는다. 그래서 다시 편집해도
 * 압축 손실이 쌓이지 않고, 되돌리기가 큰 비트맵을 쌓지 않는다.
 *
 * - 그림은 아래에서 위로 [imageLayers] 순이고, 펜은 그 전부 위에 하나다.
 * - 바탕은 늘 불투명하다. 저장 포맷이 투명을 양쪽 플랫폼에서 같게 담지 못한다.
 * - 모든 조작은 새 인스턴스를 돌려준다. 규칙을 어기는 값은 가능한 범위로 맞추거나 무시한다.
 */
data class ThumbnailEditDocument(
    val canvasWidthPx: Int,
    val canvasHeightPx: Int,
    val backgroundArgb: Int,
    val imageLayers: List<ThumbnailImageLayer>,
    val penStrokes: List<ThumbnailStroke>,
) {

    /** 펜과 모든 레이어의 지우개를 합친 수. */
    val totalStrokeCount: Int get() = penStrokes.size + imageLayers.sumOf { it.erases.size }

    /** 문서 전체의 점 수. 이것이 저장 크기를 정한다 — 점 하나가 JSON 에서 8바이트 안팎이다. */
    val totalPointCount: Int
        get() = penStrokes.sumOf { it.points.size } +
            imageLayers.sumOf { layer -> layer.erases.sumOf { it.points.size } }

    val canAddImageLayer: Boolean get() = imageLayers.size < MAX_IMAGE_LAYER_COUNT

    val canAddStroke: Boolean
        get() = totalStrokeCount < MAX_STROKE_COUNT && totalPointCount < MAX_TOTAL_POINT_COUNT

    /**
     * 캔버스의 [left]·[top]·[right]·[bottom] 구간만 남긴다. 음수나 캔버스 밖 값을 주면 그만큼
     * 넓어지고, 늘어난 자리에는 바탕색이 깔린다.
     *
     * 레이어는 캔버스와 함께 움직인다 — 잘라낸 만큼 모두 당겨 와야 보이던 그림이 그대로 보인다.
     */
    fun cropTo(left: Int, top: Int, right: Int, bottom: Int): ThumbnailEditDocument {
        val width = (right - left).coerceIn(MIN_SIDE_PX, MAX_SIDE_PX)
        val height = (bottom - top).coerceIn(MIN_SIDE_PX, MAX_SIDE_PX)
        if (left == 0 && top == 0 && width == canvasWidthPx && height == canvasHeightPx) return this

        return copy(
            canvasWidthPx = width,
            canvasHeightPx = height,
            imageLayers = imageLayers.map { layer ->
                layer.copy(
                    dstRect = layer.dstRect.translated(dx = -left.toFloat(), dy = -top.toFloat()),
                    erases = layer.erases.map { it.movedBy(dx = -left, dy = -top) },
                )
            },
            penStrokes = penStrokes.map { it.movedBy(dx = -left, dy = -top) },
        )
    }

    fun withBackground(argb: Int): ThumbnailEditDocument = copy(backgroundArgb = argb)

    /** 상한을 넘으면 아무 일도 하지 않는다. 넘을지는 [canAddImageLayer] 로 미리 알 수 있다. */
    fun addImageLayer(layer: ThumbnailImageLayer): ThumbnailEditDocument =
        if (canAddImageLayer) copy(imageLayers = imageLayers + layer.normalized()) else this

    fun removeImageLayer(index: Int): ThumbnailEditDocument =
        if (index in imageLayers.indices) {
            copy(imageLayers = imageLayers.filterIndexed { layerIndex, _ -> layerIndex != index })
        } else {
            this
        }

    fun replaceImageLayer(index: Int, layer: ThumbnailImageLayer): ThumbnailEditDocument =
        if (index in imageLayers.indices) {
            copy(imageLayers = imageLayers.toMutableList().apply { set(index, layer.normalized()) })
        } else {
            this
        }

    fun addPenStroke(stroke: ThumbnailStroke.Pen): ThumbnailEditDocument {
        val normalized = stroke.normalizedOrNull() ?: return this
        return if (canAddStroke) copy(penStrokes = penStrokes + normalized) else this
    }

    /** 펜 레이어를 지운다. 펜과 같은 목록에 들어가 지우고 다시 그린 순서가 남는다. */
    fun eraseOnPen(stroke: ThumbnailStroke.Erase): ThumbnailEditDocument {
        val normalized = stroke.normalizedOrNull() ?: return this
        return if (canAddStroke) copy(penStrokes = penStrokes + normalized) else this
    }

    fun eraseOnImage(index: Int, stroke: ThumbnailStroke.Erase): ThumbnailEditDocument {
        if (index !in imageLayers.indices) return this
        val normalized = stroke.normalizedOrNull() ?: return this
        if (!canAddStroke) return this
        return copy(
            imageLayers = imageLayers.toMutableList().apply {
                val layer = this[index]
                set(index, layer.copy(erases = layer.erases + normalized))
            }
        )
    }

    companion object {

        /** 리스트의 가장 작은 썸네일 자리(48dp)를 고밀도 기기에서도 채울 만한 하한. */
        const val MIN_SIDE_PX = 64

        /** 앱이 다루는 그림의 긴 변 상한과 같다. 더 키워도 저장될 때 줄어든다. */
        const val MAX_SIDE_PX = 2048

        const val DEFAULT_SIDE_PX = 512

        /** 받아온 정본까지 레이어로 치므로, 펜 하나를 더해 다섯 장이 상한이다. */
        const val MAX_IMAGE_LAYER_COUNT = 4

        const val MAX_STROKE_COUNT = 300

        /** 문서 하나가 DB 한 행에 들어갈 크기(약 160KB)로 묶는 상한. */
        const val MAX_TOTAL_POINT_COUNT = 20_000

        const val OPAQUE_BLACK_ARGB: Int = 0xFF000000.toInt()

        /** 받아온 썸네일이 없을 때. 정사각 바탕만 있는 문서다. */
        fun empty(backgroundArgb: Int = OPAQUE_BLACK_ARGB) = ThumbnailEditDocument(
            canvasWidthPx = DEFAULT_SIDE_PX,
            canvasHeightPx = DEFAULT_SIDE_PX,
            backgroundArgb = backgroundArgb,
            imageLayers = emptyList(),
            penStrokes = emptyList(),
        )

        /**
         * 받아온 썸네일로 문서를 연다. 캔버스는 그 그림의 비율을 그대로 쓰고, 상한을 넘으면
         * 비율을 지키며 줄인다.
         */
        fun fromBaseImage(
            imageFileNameWithExt: String,
            imageWidthPx: Int,
            imageHeightPx: Int,
            backgroundArgb: Int = OPAQUE_BLACK_ARGB,
        ): ThumbnailEditDocument {
            val longSide = maxOf(imageWidthPx, imageHeightPx)
            val scale = if (longSide > MAX_SIDE_PX) MAX_SIDE_PX.toFloat() / longSide else 1f
            val width = (imageWidthPx * scale).roundToInt().coerceIn(MIN_SIDE_PX, MAX_SIDE_PX)
            val height = (imageHeightPx * scale).roundToInt().coerceIn(MIN_SIDE_PX, MAX_SIDE_PX)

            return ThumbnailEditDocument(
                canvasWidthPx = width,
                canvasHeightPx = height,
                backgroundArgb = backgroundArgb,
                imageLayers = listOf(
                    ThumbnailImageLayer.filling(
                        imageFileNameWithExt = imageFileNameWithExt,
                        isBase = true,
                        canvasWidthPx = width,
                        canvasHeightPx = height,
                    )
                ),
                penStrokes = emptyList(),
            )
        }
    }
}

private fun ThumbnailImageLayer.normalized() = copy(
    opacity = opacity.coerceIn(0f, 1f),
    // 원본 밖은 떼어 올 수 없다.
    srcCrop = ThumbnailRect(
        left = srcCrop.left.coerceIn(0f, 1f),
        top = srcCrop.top.coerceIn(0f, 1f),
        right = srcCrop.right.coerceIn(0f, 1f),
        bottom = srcCrop.bottom.coerceIn(0f, 1f),
    ),
)

private fun ThumbnailStroke.movedBy(dx: Int, dy: Int): ThumbnailStroke = when (this) {
    is ThumbnailStroke.Pen -> copy(points = points.movedBy(dx = dx, dy = dy))
    is ThumbnailStroke.Erase -> movedBy(dx = dx, dy = dy)
}

private fun ThumbnailStroke.Erase.movedBy(dx: Int, dy: Int): ThumbnailStroke.Erase =
    copy(points = points.movedBy(dx = dx, dy = dy))

private fun List<ThumbnailPoint>.movedBy(dx: Int, dy: Int) =
    map { ThumbnailPoint(x = it.x + dx, y = it.y + dy) }

/** 점이 하나도 없는 획은 그릴 것이 없어 버린다. */
private fun ThumbnailStroke.Pen.normalizedOrNull(): ThumbnailStroke.Pen? =
    takeIf { points.isNotEmpty() }?.copy(
        points = ThumbnailStroke.simplifiedWithin(points),
        widthPx = widthPx.coerceIn(ThumbnailStroke.MIN_WIDTH_PX, ThumbnailStroke.MAX_WIDTH_PX),
        opacity = opacity.coerceIn(0f, 1f),
    )

private fun ThumbnailStroke.Erase.normalizedOrNull(): ThumbnailStroke.Erase? =
    takeIf { points.isNotEmpty() }?.copy(
        points = ThumbnailStroke.simplifiedWithin(points),
        widthPx = widthPx.coerceIn(ThumbnailStroke.MIN_WIDTH_PX, ThumbnailStroke.MAX_WIDTH_PX),
    )
