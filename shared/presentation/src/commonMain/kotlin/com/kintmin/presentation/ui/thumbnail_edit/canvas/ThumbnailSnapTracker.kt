package com.kintmin.presentation.ui.thumbnail_edit.canvas

import kotlin.math.abs

/**
 * 가까운 자리에 자석처럼 붙인다. **붙는 거리와 떨어지는 거리가 다르다** — 같으면 경계에서
 * 붙었다 떨어졌다 떨린다.
 *
 * 한 축을 맡는다. 가로세로 둘 다 붙이려면 두 개를 쓴다.
 */
class ThumbnailSnapTracker {

    private var snappedTo: Float? = null

    val isSnapped: Boolean get() = snappedTo != null

    /**
     * 거리는 호출할 때마다 받는다 — 손맛이 배율과 무관하게 일정하려면 화면 거리를 문서 거리로
     * 환산해 넘겨야 하고, 그 값은 줌에 따라 바뀐다.
     */
    fun apply(value: Float, targets: List<Float>, enterDistance: Float, exitDistance: Float): Float {
        val current = snappedTo
        if (current != null) {
            // 붙어 있는 동안은 더 멀리 끌어야 떨어진다.
            if (abs(value - current) <= exitDistance) return current
            snappedTo = null
        }

        val nearest = targets.minByOrNull { abs(value - it) } ?: return value
        if (abs(value - nearest) > enterDistance) return value

        snappedTo = nearest
        return nearest
    }

    fun reset() {
        snappedTo = null
    }
}
