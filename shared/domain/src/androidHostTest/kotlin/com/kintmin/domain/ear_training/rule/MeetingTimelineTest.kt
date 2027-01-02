package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeetingTimelineTest {

    /** 첫 생물은 처음부터 만나 있다. */
    private val meetings = SeaCreature.entries.drop(1).map(::MeetingTimeline)

    @Test
    fun `두근거리다 나타나고 이름과 소개글이 차례로 나온 뒤에 끝난다`() = meetings.forEach { meeting ->
        val order = meeting.beats + listOfNotNull(meeting.burstAt, meeting.seaAt, meeting.nameAt, meeting.storyAt, meeting.endAt)

        assertEquals("${meeting.met}", order.distinct().sorted(), order)
    }

    @Test
    fun `새 바다는 그 바다에서 처음 만나는 생물에게서만 번진다`() {
        val opening = meetings.filter { it.seaAt != null }

        assertEquals(Sea.entries.drop(1), opening.map { it.met.sea })
        assertTrue(opening.all { it.previous.sea < it.met.sea })
    }

    @Test
    fun `그림이 바뀌는 때마다 소리가 난다`() = meetings.forEach { meeting ->
        val score = meeting.sound().score
        val starts = score.layers.filterIsInstance<MelodyNoteLayer>().flatMap { it.notes }.map { score.msOf(it.startTick) }
        val moments = meeting.beats + meeting.burstAt + listOfNotNull(meeting.seaAt, meeting.nameAt.takeIf { meeting.seaAt != null })

        moments.forEach { at ->
            val heardAtMs = ((at - SOUND_LEAD_SECONDS) * 1000).toLong()
            assertTrue("${meeting.met} $at", starts.any { abs(it - heardAtMs) <= 2 })
        }
    }
}
