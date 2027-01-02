package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthTimelineTest {

    private fun timeline(hitCount: Int, from: Int = 100) =
        checkNotNull(GrowthTimeline.of(SeaCreatureGrowth(from), SeaCreatureGrowth(from + hitCount), hitCount))

    @Test
    fun `자란 것이 없거나 길이를 아직 읽지 못했으면 보여 줄 것이 없다`() {
        val growth = SeaCreatureGrowth(100)

        assertNull(GrowthTimeline.of(growth, growth, hitCount = 0))
        assertNull(GrowthTimeline.of(null, growth, hitCount = 3))
        assertNotNull(GrowthTimeline.of(growth, growth.grownBy(1), hitCount = 1))
    }

    @Test
    fun `방울은 앞의 것이 들어간 뒤에 들어가고 다 들어간 뒤에 빛난다`() = listOf(1, 2, 7, 300).forEach { hitCount ->
        val timeline = timeline(hitCount)

        timeline.gulps.zipWithNext { before, after -> assertTrue("$hitCount", before < after) }
        assertTrue("$hitCount", timeline.glowAt > timeline.gulps.last())
    }

    @Test
    fun `아무리 많이 맞혀도 기다리는 시간이 끝없이 길어지지 않는다`() {
        assertEquals(timeline(hitCount = 300).glowAt, timeline(hitCount = 600).glowAt, 0f)
    }

    @Test
    fun `먼 길에서는 지나온 표지를 알리고 지나지 않았으면 알리지 않는다`() {
        val far = SeaCreature.entries.map { SeaCreatureGrowth(it.metAtMillimeters) }.filter { it.waypoints.isNotEmpty() }
        assertTrue(far.isNotEmpty())

        far.flatMap { it.waypoints }.forEach { waypoint ->
            val before = SeaCreatureGrowth(waypoint.millimeters - 1)
            val reached = SeaCreatureGrowth(waypoint.millimeters)
            assertEquals(waypoint, GrowthTimeline.of(before, reached, hitCount = 1)?.passedWaypoint)
            assertNull("이미 지난 표지", GrowthTimeline.of(reached, reached.grownBy(1), hitCount = 1)?.passedWaypoint)
        }
    }

    @Test
    fun `표지는 두 생물을 만나는 사이에만 있다`() = SeaCreature.entries.forEach { creature ->
        val growth = SeaCreatureGrowth(creature.metAtMillimeters)

        growth.waypoints.forEach { assertEquals(creature, SeaCreatureGrowth(it.millimeters).creature) }
        assertTrue("$creature", growth.waypoints.none { it.millimeters == creature.metAtMillimeters })
    }
}
