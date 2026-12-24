package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyChordAnswer
import com.kintmin.domain.ear_training.model.MelodyChordQuestion
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.melody_studio.model.MelodyLayer
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.rule.MelodyMixer
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class MelodyChordQuestionTest {

    private val questions: Map<EarTestLevel, List<MelodyChordQuestion>> = EarTestLevel.entries.associateWith { level ->
        val random = Random(1)
        generateSequence(nextMelodyChordQuestion(level, previous = null, random)) { nextMelodyChordQuestion(level, it, random) }
            .take(1_000)
            .toList()
    }
    private val pairQuestions = questions.filterKeys { it != EarTestLevel.ADVANCED }
    private val roleQuestions = questions.getValue(EarTestLevel.ADVANCED)

    private val MelodyScore.noteLayers get() = layers.map { it as MelodyNoteLayer }

    /** 화음을 까는 레이어와 그 위의 멜로디 음들. */
    private val MelodyScore.chordNotes: List<MelodyNote> get() = noteLayers.last().notes
    private val MelodyScore.melodyNotes: List<MelodyNote> get() = noteLayers.first().notes

    private fun MelodyChordQuestion.toneOf(midi: Int) = (midi - doMidi).mod(SEMITONES_PER_OCTAVE)

    /** 두 음 사이가 반음이나 그 자리바꿈이면 부딪친다. */
    private fun MelodyChordQuestion.clashesWith(chord: ProgressionChord) = chord.toneClasses.any { tone ->
        abs(tone - melody).let { minOf(it, SEMITONES_PER_OCTAVE - it) } == 1
    }

    @Test
    fun `그 난이도의 보기가 모두 답으로 나오고 도의 높이는 문제마다 바뀐다`() {
        questions.forEach { (level, questions) ->
            assertEquals(level.melodyChordAnswers.toSet(), questions.map { it.answer }.toSet())
            questions.zipWithNext { previous, next -> assertNotEquals(previous.doMidi, next.doMidi) }
        }
    }

    @Test
    fun `두 화음 중 답인 쪽에만 멜로디가 들어 있고 초급만 다른 쪽과 반음으로 부딪친다`() {
        pairQuestions.forEach { (level, questions) ->
            questions.forEach { question ->
                val answerIndex = if (question.answer == MelodyChordAnswer.FIRST_CHORD) 0 else 1
                val other = question.chords[1 - answerIndex]

                assertTrue(question.melody in question.chords[answerIndex].toneClasses)
                assertTrue(question.melody !in other.toneClasses)
                assertEquals(level == EarTestLevel.BEGINNER, question.clashesWith(other))
            }
        }
    }

    @Test
    fun `어느 화음 짝이든 멜로디에 따라 양쪽이 모두 답이 된다`() {
        pairQuestions.values.forEach { questions ->
            questions.groupBy { it.chords.toSet() }.forEach { (chords, sames) ->
                val answers = sames.map { if (it.answer == MelodyChordAnswer.FIRST_CHORD) it.chords.first() else it.chords.last() }
                assertEquals(chords, answers.toSet())
            }
        }
    }

    @Test
    fun `맡은 자리가 화음과 맞고 같은 계이름이라도 화음에 따라 자리가 달라진다`() {
        roleQuestions.forEach { question ->
            val role = when (question.chords.single().toneClasses.indexOf(question.melody)) {
                0 -> MelodyChordAnswer.ROOT
                1 -> MelodyChordAnswer.THIRD
                2 -> MelodyChordAnswer.FIFTH
                else -> MelodyChordAnswer.OUTSIDE
            }
            assertEquals(role, question.answer)
        }
        roleQuestions.groupBy { it.melody }.forEach { (melody, sames) ->
            assertTrue("$melody", sames.map { it.answer }.toSet().size > 1)
        }
    }

    @Test
    fun `멜로디는 떨리지 않는 다른 음색으로 화음의 모든 음보다 높게 울린다`() {
        questions.values.flatten().forEach { question ->
            val sound = question.soundOf(EarTestPart.QUESTION).score
            val layers = sound.noteLayers

            assertEquals(2, layers.map { it.instrument.patch.waveform }.toSet().size)
            assertTrue(layers.all { it.instrument.patch.vibratoCents == 0 })
            assertTrue(sound.melodyNotes.minOf { it.midi } > sound.chordNotes.maxOf { it.midi })
            assertEquals(setOf(question.melody), sound.melodyNotes.map { question.toneOf(it.midi) }.toSet())
        }
    }

    @Test
    fun `멜로디가 화음에 묻히지 않는다`() {
        questions.values.map { it.first() }.forEach { question ->
            val score = question.soundOf(EarTestPart.QUESTION).score
            val melodyMs = score.msOf(score.melodyNotes.first().startTick)
            fun energyOf(layer: MelodyLayer): Double {
                val sampleRate = 44_100
                val from = (melodyMs * sampleRate / 1_000).toInt()
                val out = FloatArray((from + sampleRate) * 2)
                MelodyMixer(listOf(layer), score.bpm.toDouble(), sampleRate) { null }.render(out, out.size / 2)
                return out.drop(from * 2).sumOf { it.toDouble() * it }
            }

            assertTrue("$question", energyOf(score.layers.first()) >= energyOf(score.layers.last()))
        }
    }

    @Test
    fun `맡은 자리를 묻는 문제만 도를 먼저 들려준다`() {
        questions.forEach { (level, questions) ->
            questions.forEach { assertEquals(level == EarTestLevel.ADVANCED, it.soundOf(EarTestPart.WHOLE).leadInMs > 0) }
        }
    }

    @Test
    fun `풀이에서 화음 밖의 멜로디는 한 음 안에서 움직여 화음 안으로 들어간다`() {
        questions.values.flatten().filter { question -> question.chords.any { question.melody !in it.toneClasses } }.forEach { question ->
            val chord = question.chords.single { question.melody !in it.toneClasses }
            val (from, to) = question.soundOf(EarTestPart.SOLUTION).score.melodyNotes.takeLast(2).map { it.midi }

            assertEquals(question.melody, question.toneOf(from))
            assertTrue(question.toneOf(to) in chord.toneClasses)
            assertEquals(question.resolutionInto(chord), question.toneOf(to))
            assertTrue(abs(to - from) in 1..2)
        }
    }

    @Test
    fun `채점한 뒤 누른 자리의 음이 같은 화음 위에서 울린다`() {
        roleQuestions.forEach { question ->
            val tones = question.chords.single().toneClasses
            fun toneOfAnswer(answer: MelodyChordAnswer) = question.toneOf(question.soundOfAnswer(answer).melodyNotes.single().midi)

            assertEquals(question.melody, toneOfAnswer(question.answer))
            assertEquals(tones, listOf(MelodyChordAnswer.ROOT, MelodyChordAnswer.THIRD, MelodyChordAnswer.FIFTH).map(::toneOfAnswer))
            assertTrue(toneOfAnswer(MelodyChordAnswer.OUTSIDE) !in tones)
        }
    }
}
