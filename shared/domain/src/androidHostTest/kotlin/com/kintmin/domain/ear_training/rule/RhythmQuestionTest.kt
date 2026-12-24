package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.RhythmDrum
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RhythmQuestionTest {

    private val questions: Map<EarTestLevel, List<RhythmQuestion>> = EarTestLevel.entries.associateWith { level ->
        val random = Random(1)
        generateSequence(nextRhythmQuestion(level, previous = null, random)) { nextRhythmQuestion(level, it, random) }
            .take(1_000)
            .toList()
    }

    private val EarTestSound.drumNotes
        get() = score.layers.map { it as MelodyNoteLayer }.filter { it.instrument.isDrums }.flatMap { it.notes }

    /** 울린 소리에서 [bar] 번째 마디에 난 맞힐 소리. 칸에서 벗어나 울리면 실패한다. */
    private fun RhythmQuestion.hitsIn(sound: EarTestSound, bar: Int): Set<RhythmHit> {
        val ticksPerBar = sound.score.ticksPerBar
        return sound.drumNotes.filter { it.startTick / ticksPerBar == bar }.map { note ->
            val drum = RhythmDrum.entries.single { it.midi == note.midi }
            assertEquals(0, note.startTick * cellsPerBeat % TICKS_PER_BEAT)
            RhythmHit(drum, note.startTick % ticksPerBar * cellsPerBeat / TICKS_PER_BEAT)
        }.toSet()
    }

    @Test
    fun `고를 수 있는 칸에서만 울리고 줄마다 울리는 칸이 있으며 앞 문제와 다르다`() {
        questions.values.forEach { questions ->
            questions.forEach { question ->
                assertTrue(question.answer.all { it.cell in 0 until question.cellCount })
                assertEquals(question.drums.toSet(), question.answer.map { it.drum }.toSet())
            }
            questions.zipWithNext { previous, next -> assertNotEquals(previous, next) }
        }
    }

    @Test
    fun `초급은 박과 박 사이에서 모두 울리고 중급은 16분음표와 당김음이 있다`() {
        questions.getValue(EarTestLevel.BEGINNER).forEach { question ->
            assertEquals(setOf(0, 1), question.answer.map { it.cell % question.cellsPerBeat }.toSet())
        }
        questions.getValue(EarTestLevel.INTERMEDIATE).forEach { question ->
            val cells = question.answer.map { it.cell }
            val gaps = (cells.sorted() + question.cellCount).zipWithNext()

            assertTrue("$question", cells.any { it % 2 == 1 })
            assertTrue("$question", gaps.any { (from, to) -> from % 4 != 0 && to > (from / 4 + 1) * 4 && from < 12 })
        }
    }

    @Test
    fun `예비 박 한 마디 뒤에 정답과 똑같이 울리고 드럼이 아닌 소리가 내내 박을 알린다`() {
        questions.values.flatten().forEach { question ->
            val sound = question.sound
            val beats = sound.score.layers.map { it as MelodyNoteLayer }.filterNot { it.instrument.isDrums }

            assertEquals(emptySet<RhythmHit>(), question.hitsIn(sound, bar = 0))
            assertEquals(question.answer, question.hitsIn(sound, bar = 1))
            assertEquals(sound.score.msOf(sound.score.ticksPerBar), sound.leadInMs)
            assertEquals(
                List(2 * RhythmQuestion.BEATS) { it * TICKS_PER_BEAT },
                beats.single().notes.map { it.startTick },
            )
        }
    }

    @Test
    fun `풀이는 채운 리듬을 먼저 정답을 나중에 들려준다`() {
        questions.values.forEach { questions ->
            val (question, other) = questions
            val sound = question.soundOfComparison(other.answer)

            assertEquals(
                listOf(emptySet(), other.answer, emptySet(), question.answer),
                List(4) { question.hitsIn(sound, bar = it) },
            )
        }
    }

    @Test
    fun `예비 박마다 남은 수를 세고 리듬이 시작하는 박에 0이 되며 풀이에서는 두 번 센다`() {
        questions.values.map { it.first() }.forEach { question ->
            fun countdownsOf(sound: EarTestSound, bars: Int) =
                List(bars * RhythmQuestion.BEATS) { sound.countdownAt(sound.score.msOf(it * TICKS_PER_BEAT)) }

            val counted = listOf(4, 3, 2, 1, 0, null, null, null)
            assertEquals(counted, countdownsOf(question.sound, bars = 2))
            assertEquals(counted + counted, countdownsOf(question.soundOfComparison(question.answer), bars = 4))
        }
    }
}
