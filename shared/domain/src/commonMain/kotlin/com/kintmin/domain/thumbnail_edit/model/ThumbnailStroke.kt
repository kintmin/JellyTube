package com.kintmin.domain.thumbnail_edit.model

import kotlin.math.abs
import kotlin.math.hypot

/**
 * 한 번에 그은 선. 펜과 지우개가 **한 목록에 시간순으로** 들어가므로, 지운 뒤 다시 그린 순서가
 * 그대로 재현된다.
 */
sealed interface ThumbnailStroke {

    val points: List<ThumbnailPoint>
    val widthPx: Float

    data class Pen(
        override val points: List<ThumbnailPoint>,
        override val widthPx: Float,
        val colorArgb: Int,
        val opacity: Float,
    ) : ThumbnailStroke

    data class Erase(
        override val points: List<ThumbnailPoint>,
        override val widthPx: Float,
    ) : ThumbnailStroke

    companion object {

        /** 1px 까지 줄일 수 있다. 그보다 가늘면 그려지지 않는다. */
        const val MIN_WIDTH_PX = 1f

        const val MAX_WIDTH_PX = 512f

        /** 획 하나가 담을 점 수. 넘으면 [simplifiedWithin] 이 더 거칠게 줄인다. */
        const val MAX_POINT_COUNT = 1_000

        /** 이만큼 벗어나지 않는 점은 버린다. 1px 격자에서 눈에 보이지 않는 차이다. */
        const val SIMPLIFY_TOLERANCE_PX = 0.5f

        /**
         * 선 모양을 지키면서 점을 줄인다(Ramer-Douglas-Peucker).
         *
         * 손가락은 1px 마다 점을 만들어, 그대로 담으면 문서가 수 MB 가 된다. 곧은 구간은 양 끝
         * 두 점으로 충분하다.
         */
        fun simplify(
            points: List<ThumbnailPoint>,
            tolerancePx: Float = SIMPLIFY_TOLERANCE_PX,
        ): List<ThumbnailPoint> {
            if (points.size <= 2) return points

            val keep = BooleanArray(points.size)
            keep[0] = true
            keep[points.lastIndex] = true

            // 재귀로 쓰면 긴 획에서 스택 깊이가 점 수만큼 깊어질 수 있다.
            val pending = ArrayDeque<Pair<Int, Int>>()
            pending.addLast(0 to points.lastIndex)
            while (pending.isNotEmpty()) {
                val (first, last) = pending.removeLast()
                if (last - first < 2) continue

                var farthest = -1
                var maxDistance = 0f
                for (index in first + 1 until last) {
                    val distance = distanceFromLine(points[index], points[first], points[last])
                    if (distance > maxDistance) {
                        maxDistance = distance
                        farthest = index
                    }
                }
                if (maxDistance <= tolerancePx || farthest < 0) continue

                keep[farthest] = true
                pending.addLast(first to farthest)
                pending.addLast(farthest to last)
            }

            return points.filterIndexed { index, _ -> keep[index] }
        }

        /**
         * [maxCount] 안에 들어올 때까지 허용 오차를 키워 가며 줄인다. 오차가 캔버스보다 커지면
         * 양 끝 두 점만 남으므로 반드시 끝난다.
         */
        fun simplifiedWithin(
            points: List<ThumbnailPoint>,
            maxCount: Int = MAX_POINT_COUNT,
        ): List<ThumbnailPoint> {
            var tolerance = SIMPLIFY_TOLERANCE_PX
            var simplified = simplify(points, tolerance)
            while (simplified.size > maxCount) {
                tolerance *= 2f
                simplified = simplify(points, tolerance)
            }
            return simplified
        }

        /** [point] 에서 [from]·[to] 를 지나는 직선까지의 거리. 두 점이 같으면 그 점까지의 거리다. */
        private fun distanceFromLine(
            point: ThumbnailPoint,
            from: ThumbnailPoint,
            to: ThumbnailPoint,
        ): Float {
            val dx = (to.x - from.x).toFloat()
            val dy = (to.y - from.y).toFloat()
            val px = (point.x - from.x).toFloat()
            val py = (point.y - from.y).toFloat()
            val length = hypot(dx, dy)
            if (length == 0f) return hypot(px, py)
            return abs(dy * px - dx * py) / length
        }
    }
}
