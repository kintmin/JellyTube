package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthSoundsTest {

    private fun timelineIn(sea: Sea, hitCount: Int = 5): GrowthTimeline {
        val previous = SeaCreatureGrowth(SeaCreature.entries.first { it.sea == sea }.metAtMillimeters)
        return checkNotNull(GrowthTimeline.of(previous, previous.grownBy(hitCount), hitCount))
    }

    /** [from] 초부터 [seconds] 초 동안 계산해 둔 소리의 가장 큰 크기. */
    private fun CueSound.loudest(from: Float, seconds: Float = .03f): Float {
        val pcm = checkNotNull(pcm)
        val out = FloatArray((seconds * pcm.sampleRate).toInt() * 2)
        pcm.read((from * pcm.sampleRate).toLong(), out, out.size / 2)
        return out.maxOf(::abs)
    }

    private val CueSound.notes get() = score.layers.filterIsInstance<MelodyNoteLayer>()

    @Test
    fun `방울이 들어가는 때마다 방울 소리와 음이 함께 나고 그전에는 조용하다`() = Sea.entries.forEach { sea ->
        val timeline = timelineIn(sea)
        val cue = timeline.sound()

        val gulps = timeline.gulps.map { it - SOUND_LEAD_SECONDS }
        assertEquals("$sea", 0f, cue.loudest(from = 0f, seconds = gulps.first()), 0f)
        gulps.forEach { at ->
            assertTrue("$sea 방울", cue.loudest(at) > .1f)
            val startMs = (at * 1000).toLong()
            assertTrue("$sea 음", cue.notes.any { layer -> layer.notes.any { abs(cue.score.msOf(it.startTick) - startMs) <= 2 } })
        }
    }

    @Test
    fun `깊은 바다일수록 낮은 음으로 맺는다`() {
        val lowest = Sea.entries.map { sea ->
            timelineIn(sea).sound().notes.filter { it.instrument == MelodyInstrument.PIANO }.flatMap { it.notes }.minOf { it.midi }
        }

        lowest.zipWithNext { shallow, deep -> assertTrue("$lowest", deep < shallow) }
    }

    @Test
    fun `표지를 지났을 때만 알리는 소리가 더 붙는다`() {
        val waypoint = SeaCreature.entries.firstNotNullOf { SeaCreatureGrowth(it.metAtMillimeters).waypoints.firstOrNull() }
        fun endOf(from: Int) = checkNotNull(GrowthTimeline.of(SeaCreatureGrowth(from), SeaCreatureGrowth(from + 1), hitCount = 1)).sound().score.endMs

        assertTrue(endOf(waypoint.millimeters - 1) > endOf(waypoint.millimeters))
    }

    @Test
    fun `계산한 소리가 없는 자리를 읽어도 조용하다`() {
        val cue = hitSoundIn(Sea.DEEP)

        assertEquals(0f, cue.loudest(from = -1f), 0f)
        assertEquals(0f, cue.loudest(from = 60f), 0f)
    }
}
