package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionQuestionTest {

    private val questionsByTonality: Map<Tonality, Map<EarTestLevel, List<ProgressionQuestion>>> = Tonality.entries.associateWith { tonality ->
        EarTestLevel.entries.associateWith { level ->
            val random = Random(1)
            generateSequence(nextProgressionQuestion(level, tonality, previous = null, random)) { nextProgressionQuestion(level, tonality, it, random) }
                .take(1_000)
                .toList()
        }
    }
    private val allQuestions = questionsByTonality.values.flatMap { it.values.flatten() }

    private val ProgressionChord.pitchClasses: Set<Int>
        get() = kind.pitchClasses.map { (root + it) % SEMITONES_PER_OCTAVE }.toSet()

    private fun ProgressionQuestion.midisOf(chord: ProgressionChord): List<Int> =
        (soundOfChord(chord).layers.single() as MelodyNoteLayer).notes.map { it.midi }

    @Test
    fun `그 난이도의 화음이 모두 나오고 다른 화음은 나오지 않는다`() {
        questionsByTonality.forEach { (tonality, questions) ->
            questions.forEach { (level, questions) ->
                assertTrue(questions.all { it.answer.size == PROGRESSION_LENGTH })
                assertEquals(tonality.progressionChords(level).toSet(), questions.flatMap { it.answer }.toSet())
            }
        }
    }

    @Test
    fun `문제마다 그 난이도에서 새로 나온 화음이 든다`() {
        questionsByTonality.values.flatMap { it.entries }.forEach { (level, questions) ->
            assertTrue(questions.all { question -> question.answer.any { it.level == level } })
        }
    }

    @Test
    fun `화음 진행 과는 배운 화음과 새 화음만 모두 나오고 문제마다 새 화음이 하나는 든다`() {
        EarLesson.entries.map { it.questions }.filterIsInstance<LessonQuestions.Progressions>().forEach { lesson ->
            val random = Random(1)
            val answers = List(1_000) {
                nextProgressionQuestion(lesson.tonality, lesson.known, lesson.added, previous = null, random).answer
            }

            assertEquals((lesson.known + lesson.added).toSet(), answers.flatten().toSet())
            assertTrue(answers.all { chords -> chords.any { it in lesson.added } })
        }
    }

    @Test
    fun `한 조의 보기에 맨 아래 음과 구성음이 모두 같은 화음은 없다`() {
        Tonality.entries.forEach { tonality ->
            val sounds = tonality.progressionChords(EarTestLevel.ADVANCED).map { it.bass to it.pitchClasses }

            assertEquals(sounds.size, sounds.toSet().size)
        }
    }

    @Test
    fun `모든 화음은 그 조의 음으로 이루어지고 장조에서는 고급의 딸림화음만 조 밖의 음을 빌린다`() {
        fun chordsOutside(tonality: Tonality) = tonality.progressionChords(EarTestLevel.ADVANCED)
            .filterNot { (tonality.scale.pitchClasses + tonality.leadingScale.pitchClasses).containsAll(it.pitchClasses) }

        assertEquals(emptyList<ProgressionChord>(), chordsOutside(Tonality.MINOR))
        assertEquals(listOf(ProgressionChord.FIVE_OF_FIVE, ProgressionChord.FIVE_OF_SIX), chordsOutside(Tonality.MAJOR))
    }

    @Test
    fun `정답 화음의 구성음만 빠짐없이 울리고 베이스는 위의 음들과 뚜렷이 떨어진다`() {
        allQuestions.forEach { question ->
            question.voicings.zip(question.answer) { midis, chord ->
                val classes = midis.map { (it - question.tonicMidi).mod(SEMITONES_PER_OCTAVE) }
                assertEquals(chord.bass, classes.first())
                assertEquals(chord.pitchClasses, classes.toSet())
                assertTrue("$question", midis.drop(1).all { it - midis.first() > Interval.PERFECT_FOURTH.semitones })
            }
        }
    }

    @Test
    fun `7화음과 3화음은 같은 수의 음으로 울린다`() {
        assertEquals(1, allQuestions.flatMap { it.voicings }.map { it.size }.toSet().size)
    }

    @Test
    fun `문제마다 도의 높이와 진행이 바뀐다`() {
        questionsByTonality.values.flatMap { it.values }.forEach { questions ->
            questions.zipWithNext { previous, next ->
                assertNotEquals(previous.tonicMidi, next.tonicMidi)
                assertNotEquals(previous.answer, next.answer)
            }
        }
    }

    @Test
    fun `견줘 듣는 소리는 고른 진행 다음에 문제에서 울린 진행이 이어진다`() {
        val random = Random(1)
        allQuestions.shuffled(random).take(200).forEach { question ->
            val chosen = List(PROGRESSION_LENGTH) { question.tonality.progressionChords(EarTestLevel.ADVANCED).random(random) }
            val sound = question.soundOfComparison(chosen)
            val chords = sound.score.layers.filterIsInstance<MelodyNoteLayer>().single().notes
                .groupBy { it.startTick }.toSortedMap().values.map { notes -> notes.map { it.midi } }

            assertEquals(question.voicings, chords.takeLast(PROGRESSION_LENGTH))
            assertEquals(
                chosen.map { it.pitchClasses },
                chords.take(PROGRESSION_LENGTH).map { midis -> midis.map { (it - question.tonicMidi).mod(SEMITONES_PER_OCTAVE) }.toSet() },
            )
        }
    }

    @Test
    fun `채점한 뒤 정답인 화음은 문제에서 울린 그대로 들린다`() {
        allQuestions.forEach { question ->
            question.answer.distinct().forEach { chord ->
                assertEquals(question.voicings[question.answer.indexOf(chord)], question.midisOf(chord))
            }
        }
    }

    @Test
    fun `채점한 뒤 으뜸화음과 베이스가 그 바로 아래인 화음은 하나만 울린 문제에서도 붙은 높이로 들린다`() {
        val pairs = listOf(
            Triple(Tonality.MAJOR, ProgressionChord.ONE, ProgressionChord.FIVE_INVERTED),
            Triple(Tonality.MINOR, ProgressionChord.MINOR_KEY_ONE, ProgressionChord.FIVE_INVERTED),
            Triple(Tonality.MINOR, ProgressionChord.MINOR_KEY_ONE, ProgressionChord.MINOR_KEY_SEVEN),
        )
        pairs.forEach { (tonality, tonic, below) ->
            val heard = questionsByTonality.getValue(tonality).getValue(EarTestLevel.ADVANCED)
                .filter { tonic in it.answer || below in it.answer }

            assertTrue(heard.any { tonic !in it.answer } && heard.any { below !in it.answer })
            heard.forEach { question ->
                val distance = question.midisOf(tonic).first() - question.midisOf(below).first()
                assertEquals("$question", SEMITONES_PER_OCTAVE - below.bass, distance)
            }
        }
    }
}
