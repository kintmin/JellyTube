package com.kintmin.presentation.ui.thumbnail_edit.tool

import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailSnapTracker

/** 바로 세운 자리와 직각, 그리고 뒤집은 자리. 손으로 정확히 맞출 수 없는 값들이다. */
private val ROTATION_DETENTS = listOf(-180f, -90f, 0f, 90f, 180f)

/**
 * 붙는 거리와 떨어지는 거리. 슬라이더 폭이 360도를 담으므로 1도는 손가락 1px 이 안 된다 —
 * 느껴지려면 이만큼은 돼야 한다.
 */
private const val ROTATION_SNAP_ENTER_DEG = 7f
private const val ROTATION_SNAP_EXIT_DEG = 14f

/** 회전 값을 가까운 멈출 자리에 붙인다. 붙어 있는 동안은 더 멀리 끌어야 떨어진다. */
internal fun ThumbnailSnapTracker.snapRotation(deg: Float): Float = apply(
    value = deg,
    targets = ROTATION_DETENTS,
    enterDistance = ROTATION_SNAP_ENTER_DEG,
    exitDistance = ROTATION_SNAP_EXIT_DEG,
)
