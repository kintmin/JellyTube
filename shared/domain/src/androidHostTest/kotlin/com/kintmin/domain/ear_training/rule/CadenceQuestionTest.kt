package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.CadenceQuestion
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CadenceQuestionTest {

    private val questionsByTonality: Map<Tonality, Map<EarTestLevel, List<CadenceQuestion>>> = Tonality.entries.associateWith { tonality ->
        EarTestLevel.entries.associateWith { level ->
            val random = Random(1)
            generateSequence(nextCadenceQuestion(level, tonality, previous = null, random)) { nextCadenceQuestion(level, tonality, it, random) }
                .take(1_000)
                .toList()
        }
    }
    private val questions = questionsByTonality.getValue(Tonality.MAJOR)
    private val allQuestions = questionsByTonality.values.flatMap { it.values.flatten() }

    private val MelodyScore.chords: List<List<Int>>
        get() = (layers.single() as MelodyNoteLayer).notes.groupBy { it.startTick }.values.map { chord -> chord.map { it.midi } }

    private fun CadenceQuestion.degreesOf(chord: List<Int>) = chord.map { (it - tonicMidi).mod(SEMITONES_PER_OCTAVE) }

    @Test
    fun `그 난이도의 끝맺음이 모두 나오고 다른 끝맺음은 나오지 않는다`() {
        questionsByTonality.values.forEach { questions ->
            questions.forEach { (level, questions) -> assertEquals(level.cadences.toSet(), questions.map { it.answer }.toSet()) }
        }
    }

    @Test
    fun `도의 높이는 문제마다 바뀌고 끝맺음은 앞 문제와 같을 수 있다`() {
        val pairs = questions.getValue(EarTestLevel.BEGINNER).zipWithNext()

        pairs.forEach { (previous, next) -> assertNotEquals(previous.tonicMidi, next.tonicMidi) }
        assertTrue(pairs.any { (previous, next) -> previous.answer == next.answer })
    }

    @Test
    fun `둘로 줄인 끝맺음은 그 둘만 나오고, 끝 화음에 함께 든 음이 있으면 가장 높은 끝음이 서로 같다`() {
        val pairs = Cadence.entries.flatMapIndexed { index, one -> Cadence.entries.drop(index + 1).map { listOf(one, it) } }
        val random = Random(1)

        pairs.forEach { pair ->
            val asked = List(200) { nextCadenceQuestion(EarTestLevel.ADVANCED, Tonality.MAJOR, previous = null, random, pair) }

            assertEquals(pair.toSet(), asked.map { it.answer }.toSet())
            if (pair != listOf(Cadence.HALF, Cadence.DECEPTIVE)) {
                asked.forEach { question ->
                    assertEquals("$pair", 1, pair.map { question.phrases.getValue(it).voicings.last().last() }.toSet().size)
                }
            }
        }
    }

    @Test
    fun `끝맺음마다 마지막 두 화음의 베이스가 정해진 자리로 움직인다`() {
        allQuestions.forEach { question ->
            fun bassesOf(cadence: Cadence) = question.phrases.getValue(cadence).endingVoicings.map { question.degreesOf(it).first() }

            assertEquals(listOf(7, 0), bassesOf(Cadence.AUTHENTIC))
            assertEquals(listOf(7, if (question.tonality == Tonality.MINOR) 8 else 9), bassesOf(Cadence.DECEPTIVE))
            assertEquals(listOf(5, 0), bassesOf(Cadence.PLAGAL))
            assertEquals(7, bassesOf(Cadence.HALF).last())
        }
    }

    @Test
    fun `한 문제의 끝맺음들은 앞부분과 길이가 같고 화음이 제자리에서 되풀이되지 않는다`() {
        allQuestions.forEach { question ->
            assertEquals(1, question.phrases.values.map { it.voicings.dropLast(2) }.toSet().size)
            question.phrases.values.map { it.voicings }.forEach { phrase ->
                assertEquals(question.phrases.getValue(question.answer).voicings.size, phrase.size)
                phrase.zipWithNext { chord, next -> assertNotEquals(chord, next) }
            }
        }
    }

    @Test
    fun `가장 높은 끝음은 초급에서 보기마다 같고 다른 난이도에서도 한 끝맺음에서만 나오지 않는다`() {
        fun CadenceQuestion.lastTopOf(cadence: Cadence) = degreesOf(phrases.getValue(cadence).voicings.last()).last()

        questionsByTonality.forEach { (tonality, questions) ->
            questions.getValue(EarTestLevel.BEGINNER).forEach { question ->
                assertEquals(1, EarTestLevel.BEGINNER.cadences.map { question.lastTopOf(it) }.toSet().size)
            }
            questions.forEach { (level, questions) ->
                val cadencesByTop = questions
                    .flatMap { question -> level.cadences.map { question.lastTopOf(it) to it } }
                    .groupBy({ it.first }, { it.second })
                cadencesByTop.forEach { (top, cadences) -> assertTrue("$tonality $level $top", cadences.toSet().size > 1) }
            }
        }
    }

    @Test
    fun `알려 주는 화음이 실제로 울린 화음과 같다`() {
        allQuestions.flatMap { question -> question.phrases.values.map { question to it } }.forEach { (question, phrase) ->
            val sounded = phrase.endingVoicings.map { question.degreesOf(it).toSet() }

            assertEquals(phrase.ending.map { chord -> chord.tones.upper.toSet() + chord.bass }, sounded)
        }
    }

    @Test
    fun `문제 앞에는 으뜸화음과 으뜸음만 들려준다`() {
        allQuestions.forEach { question ->
            val sound = question.soundOf(EarTestPart.WHOLE, chosen = null)
            val leadIn = (sound.score.layers.single() as MelodyNoteLayer).notes
                .filter { sound.score.msOf(it.startTick) < sound.leadInMs }
                .map { it.midi }

            assertEquals(question.tonicMidi, leadIn.last())
            assertEquals(setOf(0, if (question.tonality == Tonality.MINOR) 3 else 4, 7), question.degreesOf(leadIn).toSet())
        }
    }

    @Test
    fun `틀리면 고른 끝맺음과 정답을 같은 앞부분에 붙여 이어 들려주고 맞히면 정답의 끝만 들려준다`() {
        val question = allQuestions.first { it.answer == Cadence.DECEPTIVE }
        val chosen = question.phrases.getValue(Cadence.AUTHENTIC).voicings
        val answer = question.phrases.getValue(Cadence.DECEPTIVE).voicings

        val wrong = question.soundOf(EarTestPart.SOLUTION, chosen = Cadence.AUTHENTIC).score.chords
        val correct = question.soundOf(EarTestPart.SOLUTION, chosen = Cadence.DECEPTIVE).score.chords

        assertEquals(chosen + answer, wrong.takeLast(chosen.size + answer.size))
        assertEquals(answer.takeLast(2).map { it.take(1) } + answer.takeLast(2), correct)
    }
}
