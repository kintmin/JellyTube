package com.kintmin.domain.ear_training.model

import com.kintmin.domain.ear_training.model.SeaCreatureGrowth.Companion.FULL_GROWN_MILLIMETERS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeaCreatureGrowthTest {

    @Test
    fun `자란 길이가 그 생물을 만나는 길이에 닿는 순간 그 생물이 된다`() {
        SeaCreature.entries.zipWithNext { before, met ->
            assertEquals(before, SeaCreatureGrowth(met.metAtMillimeters - 1).creature)
            assertEquals(met, SeaCreatureGrowth(met.metAtMillimeters).creature)
        }
    }

    @Test
    fun `자랄수록 더 큰 생물을 만나고 더 깊은 바다로 간다`() {
        SeaCreature.entries.zipWithNext { before, next ->
            assertTrue("$next", before.metAtMillimeters < next.metAtMillimeters)
            assertTrue("$next", before.sea <= next.sea)
        }
    }

    @Test
    fun `새 생물을 만나면 다음 생물까지의 진행을 처음부터 다시 센다`() {
        SeaCreature.entries.zipWithNext { _, met ->
            assertTrue(SeaCreatureGrowth(met.metAtMillimeters - 1).progress < 1f)
            assertEquals(0f, SeaCreatureGrowth(met.metAtMillimeters).progress, 0f)
        }
    }

    @Test
    fun `마지막 생물은 다 자란 길이에서 멈춘다`() {
        val grown = SeaCreatureGrowth(SeaCreature.entries.last().metAtMillimeters).grownBy(FULL_GROWN_MILLIMETERS)

        assertEquals(FULL_GROWN_MILLIMETERS, grown.lengthMillimeters)
        assertEquals(1f, grown.progress, 0f)
        assertNull(grown.next)
    }

    @Test
    fun `한 번에 여럿을 지나면 지난 차례대로 모두 새로 만난다`() {
        val (_, first, second) = SeaCreature.entries
        val previous = SeaCreatureGrowth(first.metAtMillimeters - 1)
        val growth = SeaCreatureGrowth(second.metAtMillimeters)

        assertEquals(listOf(first, second), growth.creaturesMetSince(previous))
    }

    @Test
    fun `이미 만난 생물은 더 자라도 새로 만나지 않는다`() = SeaCreature.entries.forEach { creature ->
        val met = SeaCreatureGrowth(creature.metAtMillimeters)

        assertEquals(emptyList<SeaCreature>(), met.grownBy(1).creaturesMetSince(met))
    }
}
