package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.RhythmFeature
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class RhythmQuestionTest {

    private val questions = questionsOf(RhythmTest.DRUMS)
    private val melodyQuestions = questionsOf(RhythmTest.MELODY)

    private fun questionsOf(test: RhythmTest): Map<EarTestLevel, List<RhythmQuestion>> = EarTestLevel.entries.associateWith { level ->
        val random = Random(1)
        generateSequence(nextRhythmQuestion(test, level, previous = null, random)) { nextRhythmQuestion(test, level, it, random) }
            .take(1_000)
            .toList()
    }

    private val EarTestSound.drumNotes
        get() = score.layers.map { it as MelodyNoteLayer }.filter { it.instrument.isDrums }.flatMap { it.notes }

    /** 울린 소리에서 [bar] 번째 마디에 난 맞힐 소리. 칸에서 벗어나 울리면 실패한다. */
    private fun RhythmQuestion.hitsIn(sound: EarTestSound, bar: Int): Set<RhythmHit> {
        val ticksPerBar = sound.score.ticksPerBar
        return sound.drumNotes.filter { it.startTick / ticksPerBar == bar }.map { note ->
            val line = RhythmLine.entries.single { it.drumMidi == note.midi }
            assertEquals(0, note.startTick * cellsPerBeat % TICKS_PER_BEAT)
            RhythmHit(line, note.startTick % ticksPerBar * cellsPerBeat / TICKS_PER_BEAT)
        }.toSet()
    }

    @Test
    fun `고를 수 있는 칸에서만 울리고 줄마다 울리는 칸이 있으며 앞 문제와 다르다`() {
        (questions.values + melodyQuestions.values).forEach { questions ->
            questions.forEach { question ->
                assertTrue(question.answer.all { it.cell in 0 until question.cellCount })
                assertEquals(question.lines.toSet(), question.answer.map { it.line }.toSet())
            }
            questions.zipWithNext { previous, next -> assertNotEquals(previous.answer, next.answer) }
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

    /** 울린 소리에서 [bar] 번째 마디에 난 멜로디. 시작하는 칸마다 음의 높이다. */
    private fun RhythmQuestion.melodyIn(sound: EarTestSound, bar: Int): Map<Int, Int> {
        val ticksPerBar = sound.score.ticksPerBar
        return sound.melodyNotes.filter { it.startTick / ticksPerBar == bar }.associate { note ->
            assertEquals(0, note.startTick * cellsPerBeat % TICKS_PER_BEAT)
            note.startTick % ticksPerBar * cellsPerBeat / TICKS_PER_BEAT to note.midi
        }
    }

    private val EarTestSound.melodyNotes: List<MelodyNote>
        get() = score.layers.map { it as MelodyNoteLayer }.single { !it.instrument.isDrums }.notes

    @Test
    fun `멜로디는 정답의 칸에서 시작하고 음끼리 붙거나 겹치지 않으며 박은 드럼이 내내 알린다`() {
        melodyQuestions.values.flatten().forEach { question ->
            val sound = question.sound

            assertEquals(question.answer.map { it.cell }.toSet(), question.melody.keys)
            assertEquals(emptyMap<Int, Int>(), question.melodyIn(sound, bar = 0))
            assertEquals(question.melody, question.melodyIn(sound, bar = 1))
            sound.melodyNotes.sortedBy { it.startTick }.zipWithNext { note, next ->
                assertTrue(note.startTick + note.lengthTick < next.startTick)
            }
            assertEquals(List(2 * RhythmQuestion.BEATS) { it * TICKS_PER_BEAT }, sound.drumNotes.map { it.startTick })
        }
    }

    @Test
    fun `멜로디의 풀이는 맞힌 칸의 음을 그대로 두고 잘못 채운 칸에서는 울리고 있던 음을 다시 친다`() {
        val question = melodyQuestion(cells = listOf(2, 5), midis = listOf(60, 64))
        val chosen = listOf(0, 2, 3, 7).map { RhythmHit(RhythmLine.MELODY, it) }.toSet()
        val sound = question.soundOfComparison(chosen)

        assertEquals(
            listOf(emptyMap(), mapOf(0 to 60, 2 to 60, 3 to 60, 7 to 64), emptyMap(), mapOf(2 to 60, 5 to 64)),
            List(4) { question.melodyIn(sound, bar = it) },
        )
    }

    @Test
    fun `초급과 중급의 멜로디는 옆 음으로만 움직이고 고급에는 뛰는 음이 있다`() {
        fun movesOf(question: RhythmQuestion) =
            question.melody.toSortedMap().values.zipWithNext { from, to -> abs(to - from) }

        listOf(EarTestLevel.BEGINNER, EarTestLevel.INTERMEDIATE).flatMap(melodyQuestions::getValue).forEach { question ->
            assertTrue("$question", movesOf(question).all { it in 1..2 })
        }
        melodyQuestions.getValue(EarTestLevel.ADVANCED).forEach { question ->
            assertTrue("$question", movesOf(question).any { it > 2 })
        }
    }

    private fun melodyQuestion(cells: List<Int>, midis: List<Int>) = RhythmQuestion(
        test = RhythmTest.MELODY,
        lines = listOf(RhythmLine.MELODY),
        cellsPerBeat = 2,
        answer = cells.map { RhythmHit(RhythmLine.MELODY, it) }.toSet(),
        melody = cells.zip(midis).toMap(),
    )

    @Test
    fun `리듬의 특징은 실제로 울린 자리를 말한다`() {
        fun featureOf(cellsPerBeat: Int, vararg cells: Int) = RhythmQuestion(
            test = RhythmTest.DRUMS,
            lines = listOf(RhythmLine.SNARE),
            cellsPerBeat = cellsPerBeat,
            answer = cells.map { RhythmHit(RhythmLine.SNARE, it) }.toSet(),
        ).feature

        fun grooveOf(vararg snares: Int) = RhythmQuestion(
            test = RhythmTest.DRUMS,
            lines = listOf(RhythmLine.SNARE, RhythmLine.KICK),
            cellsPerBeat = 2,
            answer = snares.map { RhythmHit(RhythmLine.SNARE, it) }.toSet() + RhythmHit(RhythmLine.KICK, 0),
        ).feature

        assertEquals(RhythmFeature.Offbeat(listOf(0, 3)), featureOf(2, 0, 1, 4, 7))
        assertEquals(RhythmFeature.Syncopation(listOf(1)), featureOf(4, 0, 3, 8, 9, 14))
        assertEquals(RhythmFeature.Sixteenths(listOf(2)), featureOf(4, 0, 3, 8, 9, 10, 11))
        assertEquals(RhythmFeature.Backbeat, grooveOf(2, 6))
        assertEquals(RhythmFeature.BackbeatWithExtra, grooveOf(2, 6, 7))
        assertEquals(RhythmFeature.ShiftedBackbeat, grooveOf(3, 6))
        assertEquals(RhythmFeature.HalfTime, grooveOf(4))
    }

    @Test
    fun `모든 문제에 알려 줄 특징이 있다`() {
        (questions.values + melodyQuestions.values).flatten().forEach { question ->
            val beats = when (val feature = question.feature) {
                is RhythmFeature.Offbeat -> feature.beats
                is RhythmFeature.Syncopation -> feature.beats
                is RhythmFeature.Sixteenths -> feature.beats
                else -> return@forEach
            }
            assertTrue("$question", beats.isNotEmpty())
        }
    }
}
