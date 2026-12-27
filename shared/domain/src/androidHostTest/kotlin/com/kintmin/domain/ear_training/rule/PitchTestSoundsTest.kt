package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchTestSoundsTest {

    private val MelodyScore.notes get() = layers.filterIsInstance<MelodyNoteLayer>().flatMap { it.notes }

    @Test
    fun `상대 음감은 문제 앞에 도를 들려주고 절대 음감은 기준을 주지 않는다`() {
        val relative = PitchQuestion(PitchTest.RELATIVE_NOTE, doMidi = 58, midis = listOf(65)).soundOf(EarTestPart.WHOLE)
        val (leadIn, question) = relative.score.notes.partition { relative.score.msOf(it.startTick) < relative.leadInMs }
        assertEquals(58, leadIn.last().midi)
        assertEquals(listOf(65), question.map { it.midi })

        val absolute = PitchQuestion(PitchTest.ABSOLUTE_NOTE, doMidi = 60, midis = listOf(65)).soundOf(EarTestPart.WHOLE)
        assertEquals(listOf(65), absolute.score.notes.map { it.midi })
        assertEquals(0L, absolute.leadInMs)
    }

    @Test
    fun `단조는 도가 아니라 라를 알려 주고 그 앞의 화음도 라 위의 단화음이다`() {
        val sound = PitchQuestion(PitchTest.RELATIVE_NOTE, doMidi = 60, midis = listOf(64), Tonality.MINOR).soundOf(EarTestPart.WHOLE)
        val leadIn = sound.score.notes.filter { sound.score.msOf(it.startTick) < sound.leadInMs }

        assertEquals(57, leadIn.last().midi)
        val firstChord = leadIn.filter { it.startTick == leadIn.first().startTick }.map { (it.midi - 57).mod(12) }.toSet()
        assertEquals(setOf(0, 3, 7), firstChord)
    }

    @Test
    fun `문제만 들으면 도를 다시 알려 주지 않는다`() {
        val sound = PitchQuestion(PitchTest.RELATIVE_CHORD, doMidi = 60, midis = listOf(62, 65, 69)).soundOf(EarTestPart.QUESTION)

        assertEquals(listOf(62, 65, 69), sound.score.notes.map { it.midi })
    }

    @Test
    fun `상대 음감 한 음의 풀이는 정답에서 음계를 밟아 가까운 도에 닿는다`() {
        fun walkFrom(midi: Int) = PitchQuestion(PitchTest.RELATIVE_NOTE, doMidi = 60, midis = listOf(midi))
            .soundOf(EarTestPart.SOLUTION).score.notes.map { it.midi }

        assertEquals(listOf(60), walkFrom(60))
        assertEquals(listOf(65, 64, 62, 60), walkFrom(65))
        assertEquals(listOf(67, 69, 71, 72), walkFrom(67))
    }

    @Test
    fun `단조의 풀이는 가까운 라에 닿고 솔과 솔샤프는 저마다 라로 올라간다`() {
        fun walkFrom(midi: Int) = PitchQuestion(PitchTest.RELATIVE_NOTE, doMidi = 60, midis = listOf(midi), Tonality.MINOR)
            .soundOf(EarTestPart.SOLUTION).score.notes.map { it.midi }

        assertEquals(listOf(62, 60, 59, 57), walkFrom(62))
        assertEquals(listOf(64, 65, 67, 69), walkFrom(64))
        assertEquals(listOf(67, 69), walkFrom(67))
        assertEquals(listOf(68, 69), walkFrom(68))
        assertEquals(listOf(71, 69), walkFrom(71))
    }

    @Test
    fun `견줘 듣는 소리는 고른 음 다음에 정답에서 으뜸음까지 이어지고 여러 음이면 펼친 뒤 함께 울린다`() {
        val note = PitchQuestion(PitchTest.RELATIVE_NOTE, doMidi = 60, midis = listOf(65)).soundOfComparison(chosen = setOf(7))
        val chord = PitchQuestion(PitchTest.RELATIVE_CHORD, doMidi = 60, midis = listOf(60, 65, 69))
            .soundOfComparison(chosen = setOf(9, 5, 2))

        assertEquals(listOf(67, 65, 64, 62, 60), note.score.notes.map { it.midi })
        assertEquals(
            listOf(listOf(62, 65, 69), listOf(60), listOf(65), listOf(69), listOf(60, 65, 69)),
            chord.score.notes.groupBy { it.startTick }.toSortedMap().values.map { midis -> midis.map { it.midi } },
        )
    }

    @Test
    fun `정답인 건반은 문제에서 울린 높이로 들린다`() {
        val question = PitchQuestion(PitchTest.ABSOLUTE_CHORD, doMidi = 60, midis = listOf(69, 72, 76))

        assertTrue(question.answer.all { key -> question.soundOfKey(key).notes.single().midi in question.midis })
    }

    @Test
    fun `화음이 다음 도를 넘어가도 정답 옆 건반은 정답 옆 높이로 들린다`() {
        val question = PitchQuestion(PitchTest.ABSOLUTE_CHORD, doMidi = 48, midis = listOf(59, 63, 66))

        assertEquals(62, question.soundOfKey(2).notes.single().midi)
        assertEquals(58, question.soundOfKey(10).notes.single().midi)
    }

    @Test
    fun `한 음 문제의 건반은 왼쪽에서 오른쪽으로 높아진다`() {
        val question = PitchQuestion(PitchTest.ABSOLUTE_NOTE, doMidi = 60, midis = listOf(71))

        assertEquals((60..71).toList(), (0..11).map { question.soundOfKey(it).notes.single().midi })
    }
}
