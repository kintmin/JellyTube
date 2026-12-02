package com.kintmin.domain.thumbnail_edit.model

/**
 * 캔버스에 놓인 그림 한 장. 받아온 썸네일([isBase])도 갤러리에서 가져온 사진도 같은 모양으로 다룬다.
 *
 * [erases] 는 이 레이어에서만 지운 자리다. 레이어마다 따로 들고 있어 지우면 아래 그림이 드러난다.
 * **그 좌표는 회전이 아니라 캔버스 기준이다** — 사용자가 화면에서 본 자리를 지운다.
 */
data class ThumbnailImageLayer(
    val imageFileNameWithExt: String,
    /** 받아온 정본인지. 정본 파일은 이 문서가 소유하지 않아 문서를 버릴 때도 지우지 않는다. */
    val isBase: Boolean,
    /** 원본 안에서 떼어 올 구간. 0~1 비율이다. */
    val srcCrop: ThumbnailRect,
    /** 캔버스 안의 자리. 픽셀이다. */
    val dstRect: ThumbnailRect,
    val rotationDeg: Float,
    val opacity: Float,
    val blend: ThumbnailLayerBlend,
    val erases: List<ThumbnailStroke.Erase>,
) {

    companion object {

        /** 캔버스 전체를 채우는 레이어. 받아온 썸네일로 문서를 열 때의 모습이다. */
        fun filling(
            imageFileNameWithExt: String,
            isBase: Boolean,
            canvasWidthPx: Int,
            canvasHeightPx: Int,
        ) = ThumbnailImageLayer(
            imageFileNameWithExt = imageFileNameWithExt,
            isBase = isBase,
            srcCrop = ThumbnailRect.FULL,
            dstRect = ThumbnailRect(
                left = 0f,
                top = 0f,
                right = canvasWidthPx.toFloat(),
                bottom = canvasHeightPx.toFloat(),
            ),
            rotationDeg = 0f,
            opacity = 1f,
            blend = ThumbnailLayerBlend.Normal,
            erases = emptyList(),
        )
    }
}
