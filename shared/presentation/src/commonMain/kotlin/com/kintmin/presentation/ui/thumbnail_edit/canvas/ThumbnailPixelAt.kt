package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.floor

/** 문서 좌표가 가리키는 픽셀. 캔버스 밖이면 null 이다 — 거기에는 집을 색이 없다. */
fun thumbnailPixelAt(documentPosition: Offset, widthPx: Int, heightPx: Int): IntOffset? {
    val x = floor(documentPosition.x).toInt()
    val y = floor(documentPosition.y).toInt()
    if (x !in 0 until widthPx || y !in 0 until heightPx) return null
    return IntOffset(x = x, y = y)
}
