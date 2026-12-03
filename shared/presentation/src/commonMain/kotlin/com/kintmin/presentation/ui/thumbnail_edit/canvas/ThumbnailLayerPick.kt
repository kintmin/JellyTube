package com.kintmin.presentation.ui.thumbnail_edit.canvas

/** 그림 위에서 손가락을 내렸을 때 무엇을 집은 것인지. */
sealed interface ThumbnailLayerPick {

    data class Resize(val handle: ThumbnailHandle) : ThumbnailLayerPick

    data object MoveSelected : ThumbnailLayerPick

    data class Select(val index: Int) : ThumbnailLayerPick

    /** 그림이 없는 자리다. 캔버스를 다루려는 것이라 아무것도 가져가지 않는다. */
    data object None : ThumbnailLayerPick
}

/**
 * 핸들 → 그 자리의 맨 앞 그림 → 고른 그림 안쪽 순으로 가린다.
 *
 * **맨 앞 그림이 고른 것보다 먼저다.** 고른 것 안쪽을 먼저 보면 그 위에 겹친 그림을 집을 길이
 * 없어진다 — 한 번 고르고 나면 다른 그림을 고르지 못한다.
 */
fun pickThumbnailLayer(
    selectedIndex: Int?,
    handleUnderTouch: ThumbnailHandle?,
    topmostIndexAtPoint: Int?,
    isInsideSelected: Boolean,
): ThumbnailLayerPick = when {
    handleUnderTouch != null -> ThumbnailLayerPick.Resize(handleUnderTouch)
    topmostIndexAtPoint != null && topmostIndexAtPoint != selectedIndex ->
        ThumbnailLayerPick.Select(topmostIndexAtPoint)

    isInsideSelected -> ThumbnailLayerPick.MoveSelected
    else -> ThumbnailLayerPick.None
}
