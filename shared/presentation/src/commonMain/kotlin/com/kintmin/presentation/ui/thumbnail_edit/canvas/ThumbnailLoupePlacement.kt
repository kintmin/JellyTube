package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/**
 * 돋보기의 왼쪽 위 모서리. 손가락 위로 띄워 가려지지 않게 하고, 위가 모자라면 옆으로 비킨다.
 *
 * [minTopPx] 는 조작부가 차지한 높이다 — 그 밑으로만 둔다.
 */
fun loupeTopLeft(
    finger: Offset,
    loupeSizePx: Float,
    gapPx: Float,
    container: Size,
    marginPx: Float,
    minTopPx: Float,
): Offset {
    val maxX = (container.width - loupeSizePx - marginPx).coerceAtLeast(marginPx)
    val maxY = (container.height - loupeSizePx - marginPx).coerceAtLeast(minTopPx)

    val aboveY = finger.y - gapPx - loupeSizePx
    if (aboveY >= minTopPx) {
        return Offset(
            x = (finger.x - loupeSizePx / 2f).coerceIn(marginPx, maxX),
            y = aboveY.coerceAtMost(maxY),
        )
    }

    val rightX = finger.x + gapPx
    val x = if (rightX + loupeSizePx + marginPx <= container.width) rightX else finger.x - gapPx - loupeSizePx
    return Offset(
        x = x.coerceIn(marginPx, maxX),
        y = (finger.y - loupeSizePx / 2f).coerceIn(minTopPx, maxY),
    )
}
