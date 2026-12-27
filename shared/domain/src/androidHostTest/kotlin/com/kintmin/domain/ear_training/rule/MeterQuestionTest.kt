package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.MeterQuestion
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MeterQuestionTest {

    private val questionsByLevel: Map<EarTestLevel, List<MeterQuestion>> = EarTestLevel.entries.associateWith { level ->
        val random = Random(level.ordinal)
        generateSequence(nextMeterQuestion(level, previous = null, random)) { nextMeterQuestion(level, it, random) }
            .take(300)
            .toList()
    }
    private val questions = questionsByLevel.values.flatten()

    private val MelodyScore.hasDrums: Boolean
        get() = layers.any { it is MelodyNoteLayer && it.instrument == MelodyInstrument.DRUMS }

    @Test
    fun `난이도의 박자가 모두 답으로 나오고 바로 앞 문제와 빠르기가 다르다`() {
        questionsByLevel.forEach { (level, questions) ->
            assertEquals(level.meters.toSet(), questions.map { it.answer }.toSet())
            questions.zipWithNext { previous, next -> assertNotEquals(previous.bpm, next.bpm) }
        }
        assertFalse(EarTestLevel.BEGINNER.meters.any { it == Meter.FIVE || it == Meter.SEVEN })
        assertFalse(Meter.SEVEN in EarTestLevel.INTERMEDIATE.meters)
    }

    @Test
    fun `보기를 정해 주면 그 박자만 모두 나오고 보기마다 견줘 들을 구절이 있다`() {
        val choices = listOf(Meter.THREE, Meter.FIVE)
        val random = Random(1)

        val questions = List(100) { nextMeterQuestion(EarTestLevel.BEGINNER, previous = null, random, choices) }

        assertEquals(choices.toSet(), questions.map { it.answer }.toSet())
        assertTrue(questions.all { it.phrases.keys == choices.toSet() })
    }

    @Test
    fun `문제가 걸리는 시간만 재서는 어느 두 박자도 가려낼 수 없다`() {
        questionsByLevel.forEach { (level, questions) ->
            val lengths = questions.groupBy({ it.answer }, { it.soundOf(EarTestPart.WHOLE, chosen = null).score.endMs })

            lengths.forEach { (longer, longs) ->
                (lengths - longer).forEach { (shorter, shorts) ->
                    val hitRate = (longs + shorts).maxOf { limit ->
                        (longs.count { it > limit }.toDouble() / longs.size + shorts.count { it <= limit }.toDouble() / shorts.size) / 2
                    }
                    assertTrue("$level $longer $shorter $hitRate", hitRate < GUESSABLE_HIT_RATE)
                }
            }
        }
    }

    @Test
    fun `엇박은 중급부터 나오고 묶음이 갈리는 자리는 비우지 않는다`() {
        val splitCells = mapOf(Meter.THREE to 4, Meter.SIX_EIGHT to 3, Meter.FIVE to 6, Meter.SEVEN to 4)
        questionsByLevel.forEach { (level, questions) ->
            val bars = questions.flatMap { question -> question.phrases.flatMap { (meter, bars) -> bars.dropLast(1).map { meter to it } } }

            assertEquals("$level", level != EarTestLevel.BEGINNER, bars.any { (_, bar) -> 0 !in bar.melody })
            bars.forEach { (meter, bar) -> splitCells[meter]?.let { assertTrue("$meter $bar", it in bar.melody) } }
        }
    }

    @Test
    fun `이웃한 마디는 화음이 다르고 같은 문제의 박자들은 같은 화음을 친다`() {
        questions.forEach { question ->
            val chords = question.phrases.values.map { bars -> bars.map { it.bassMidi to it.chord } }

            assertEquals("$question", 1, chords.distinct().size)
            chords.first().zipWithNext { chord, next -> assertNotEquals("$question", chord, next) }
        }
    }

    @Test
    fun `문제에서는 박을 세지 않고 고급만 드럼을 뺀다`() {
        questionsByLevel.forEach { (level, questions) ->
            questions.forEach { question ->
                val sound = question.soundOf(EarTestPart.WHOLE, chosen = null)

                assertTrue(sound.countedBeats.isEmpty())
                assertEquals(level != EarTestLevel.ADVANCED, sound.score.hasDrums)
            }
        }
    }

    @Test
    fun `풀이는 정답의 박을 마디마다 처음부터 세고 묶음이 시작하는 박을 세게 센다`() {
        questions.forEach { question ->
            val sound = question.soundOf(EarTestPart.SOLUTION, chosen = question.answer)
            val bars = sound.countedBeats.chunked(question.answer.countsPerBar)

            assertTrue(sound.score.hasDrums)
            assertEquals(question.phrases.getValue(question.answer).size, bars.size)
            bars.forEach { bar ->
                assertEquals((1..question.answer.countsPerBar).toList(), bar.map { it.number })
                val strong = when (question.answer) {
                    Meter.FOUR, Meter.THREE -> listOf(1)
                    Meter.SIX_EIGHT, Meter.FIVE -> listOf(1, 4)
                    Meter.SEVEN -> listOf(1, 3, 5)
                }
                assertEquals(strong, bar.filter { it.isStrong }.map { it.number })
            }
        }
    }

    @Test
    fun `세는 박은 울리는 소리와 맞고 다 울리면 세지 않는다`() {
        questions.forEach { question ->
            val sound = question.soundOf(EarTestPart.SOLUTION, chosen = null)
            val basses = (sound.score.layers.first() as MelodyNoteLayer).notes

            basses.forEach { bass ->
                val beat = sound.countedBeatAt(sound.score.msOf(bass.startTick) + 1)
                assertEquals("$question", 1, beat?.number)
            }
            assertNull(sound.countedBeatAt(sound.score.endMs))
        }
    }

    @Test
    fun `틀리면 고른 박자를 먼저 정답을 나중에 들려준다`() {
        questionsByLevel.forEach { (level, questions) ->
            questions.forEach { question ->
                level.meters.filter { it != question.answer }.forEach { wrong ->
                    val sound = question.soundOf(EarTestPart.SOLUTION, chosen = wrong)
                    assertEquals(listOf(wrong, question.answer), sound.countedBeats.map { it.meter }.distinct())
                }
            }
        }
    }

    private companion object {
        /** 둘 중 하나를 찍어도 절반은 맞는다. 이보다 높으면 시간을 재는 것이 듣는 것보다 쉬운 길이 된다. */
        const val GUESSABLE_HIT_RATE = 0.8
    }
}
