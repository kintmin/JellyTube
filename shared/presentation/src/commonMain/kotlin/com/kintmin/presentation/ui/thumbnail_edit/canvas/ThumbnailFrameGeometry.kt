package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** 문서 좌표의 사각형을 지금 보고 있는 화면 자리로 옮긴다. */
internal fun Rect.toScreen(viewport: ThumbnailViewportState) = Rect(
    left = viewport.offset.x + left * viewport.scale,
    top = viewport.offset.y + top * viewport.scale,
    right = viewport.offset.x + right * viewport.scale,
    bottom = viewport.offset.y + bottom * viewport.scale,
)

internal fun Rect.handleCenter(handle: ThumbnailHandle): Offset {
    val centerX = left + width / 2f
    val centerY = top + height / 2f
    return when (handle) {
        ThumbnailHandle.Left -> Offset(x = left, y = centerY)
        ThumbnailHandle.Top -> Offset(x = centerX, y = top)
        ThumbnailHandle.Right -> Offset(x = right, y = centerY)
        ThumbnailHandle.Bottom -> Offset(x = centerX, y = bottom)
        ThumbnailHandle.TopLeft -> Offset(x = left, y = top)
        ThumbnailHandle.TopRight -> Offset(x = right, y = top)
        ThumbnailHandle.BottomLeft -> Offset(x = left, y = bottom)
        ThumbnailHandle.BottomRight -> Offset(x = right, y = bottom)
    }
}

/** 모서리를 변보다 먼저 본다 — 겹치는 자리에서 모서리를 집으려는 손이 더 흔하다. */
internal fun Rect.handleAt(position: Offset, radius: Float): ThumbnailHandle? =
    CORNERS_FIRST.firstOrNull { handle ->
        (handleCenter(handle) - position).getDistance() <= radius
    }

/** 회전해서 그려진 핸들. 그려진 자리에서 집히도록 손가락을 거꾸로 돌려 놓고 찾는다. */
internal fun Rect.handleAt(position: Offset, radius: Float, rotationDeg: Float): ThumbnailHandle? =
    handleAt(position = position.rotatedAround(pivot = center, degrees = -rotationDeg), radius = radius)

/** 회전한 사각형 안에 들어왔는지. 중심을 기준으로 거꾸로 돌려 놓고 본다. */
internal fun Rect.containsRotated(position: Offset, rotationDeg: Float): Boolean =
    contains(position.rotatedAround(pivot = center, degrees = -rotationDeg))

internal fun Offset.rotatedAround(pivot: Offset, degrees: Float): Offset {
    if (degrees == 0f) return this
    val radian = degrees * PI.toFloat() / 180f
    val cos = cos(radian)
    val sin = sin(radian)
    val dx = x - pivot.x
    val dy = y - pivot.y
    return Offset(
        x = pivot.x + dx * cos - dy * sin,
        y = pivot.y + dx * sin + dy * cos,
    )
}

/** [point] 가 [center] 에서 어느 쪽에 있는지(도). */
internal fun angleDeg(center: Offset, point: Offset): Float =
    atan2((point.y - center.y).toDouble(), (point.x - center.x).toDouble()).toFloat() * 180f / PI.toFloat()

/** 두 각 사이의 가까운 쪽 차이. 360도 경계에서 한 바퀴 돌아 버리지 않게 한다. */
internal fun shortestAngleDeltaDeg(from: Float, to: Float): Float {
    var delta = to - from
    while (delta > 180f) delta -= 360f
    while (delta < -180f) delta += 360f
    return delta
}

private val CORNERS_FIRST = listOf(
    ThumbnailHandle.TopLeft,
    ThumbnailHandle.TopRight,
    ThumbnailHandle.BottomLeft,
    ThumbnailHandle.BottomRight,
    ThumbnailHandle.Left,
    ThumbnailHandle.Top,
    ThumbnailHandle.Right,
    ThumbnailHandle.Bottom,
)
