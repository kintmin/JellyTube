package com.kintmin.domain.thumbnail_edit

import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailStrokeTest {

    private fun points(vararg xy: Int): List<ThumbnailPoint> =
        xy.toList().chunked(2).map { ThumbnailPoint(x = it[0], y = it[1]) }

    @Test
    fun `점이 둘 이하면 줄일 것이 없다`() {
        val single = points(1, 1)
        val pair = points(1, 1, 5, 5)

        assertEquals(single, ThumbnailStroke.simplify(single))
        assertEquals(pair, ThumbnailStroke.simplify(pair))
    }

    @Test
    fun `곧은 구간의 가운데 점은 버린다`() {
        val straight = points(0, 0, 10, 0, 20, 0, 30, 0, 40, 0)

        assertEquals(points(0, 0, 40, 0), ThumbnailStroke.simplify(straight))
    }

    @Test
    fun `허용 오차보다 많이 벗어난 점은 남는다`() {
        val bent = points(0, 0, 10, 5, 20, 0)

        assertEquals(bent, ThumbnailStroke.simplify(bent))
    }

    @Test
    fun `양 끝 점은 늘 남는다`() {
        val wiggle = points(0, 0, 3, 1, 6, 0, 9, 1, 12, 0)

        val simplified = ThumbnailStroke.simplify(wiggle, tolerancePx = 100f)

        assertEquals(points(0, 0, 12, 0), simplified)
    }

    @Test
    fun `점 상한을 넘으면 오차를 키워 상한 안으로 줄인다`() {
        // 한 점마다 위아래로 꺾여 허용 오차만으로는 하나도 버릴 수 없는 획
        val zigzag = (0 until 1_000).flatMap { listOf(it, if (it % 2 == 0) 0 else 40) }
        val dense = points(*zigzag.toIntArray())

        val simplified = ThumbnailStroke.simplifiedWithin(dense, maxCount = 50)

        assertTrue("${simplified.size} 개", simplified.size <= 50)
        assertEquals(dense.first(), simplified.first())
        assertEquals(dense.last(), simplified.last())
    }
}
