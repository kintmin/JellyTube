package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChordKindQuestion
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChordKindQuestionTest {

    private fun questionsOf(level: EarTestLevel): List<ChordKindQuestion> = Random(1).let { random ->
        generateSequence(nextChordKindQuestion(level.chordKinds, previous = null, random)) { nextChordKindQuestion(level.chordKinds, it, random) }
            .take(1_000)
            .toList()
    }

    private val MelodyScore.chords: List<List<Int>>
        get() = (layers.single() as MelodyNoteLayer).notes.groupBy { it.startTick }.values.map { chord -> chord.map { it.midi } }

    @Test
    fun `그 난이도의 종류가 모두 나오고 다른 종류는 나오지 않는다`() {
        EarTestLevel.entries.forEach { level ->
            assertEquals(level.chordKinds.toSet(), questionsOf(level).map { it.answer }.toSet())
        }
    }

    @Test
    fun `보기를 정해 주면 그 종류만 모두 나온다`() {
        val choices = listOf(ChordKind.MINOR, ChordKind.DIMINISHED_7)
        val random = Random(1)

        val answers = List(100) { nextChordKindQuestion(choices, previous = null, random).answer }

        assertEquals(choices.toSet(), answers.toSet())
    }

    @Test
    fun `근음은 문제마다 바뀌고 종류는 앞 문제와 같을 수 있다`() {
        val pairs = questionsOf(EarTestLevel.BEGINNER).zipWithNext()

        pairs.forEach { (previous, next) -> assertNotEquals(previous.rootMidi, next.rootMidi) }
        assertTrue(pairs.any { (previous, next) -> previous.answer == next.answer })
    }

    @Test
    fun `한 난이도나 한 과 안에는 옮기거나 자리를 바꾸면 같은 소리가 되는 종류가 없다`() {
        val lessonKinds = EarLesson.entries.map { it.questions }.filterIsInstance<LessonQuestions.ChordKinds>().map { it.choices }

        (EarTestLevel.entries.map { it.chordKinds } + lessonKinds).forEach { kinds ->
            kinds.forEach { kind ->
                val sameSounds = (0 until SEMITONES_PER_OCTAVE).map { shift ->
                    kind.pitchClasses.map { (it + shift) % SEMITONES_PER_OCTAVE }.toSet()
                }
                (kinds - kind).forEach { assertTrue("$kind $it", it.pitchClasses !in sameSounds) }
            }
        }
    }

    @Test
    fun `틀리면 고른 답과 정답을 같은 근음에서 이어 들려주고 맞히면 정답만 들려준다`() {
        val question = ChordKindQuestion(rootMidi = 60, answer = ChordKind.MINOR)

        val wrong = question.soundOf(EarTestPart.SOLUTION, chosen = ChordKind.MAJOR).score.chords
        val correct = question.soundOf(EarTestPart.SOLUTION, chosen = ChordKind.MINOR).score.chords

        assertEquals(listOf(listOf(60, 64, 67), listOf(60, 63, 67)), wrong.takeLast(2))
        assertTrue(correct.flatten().all { it in listOf(60, 63, 67) })
    }
}
