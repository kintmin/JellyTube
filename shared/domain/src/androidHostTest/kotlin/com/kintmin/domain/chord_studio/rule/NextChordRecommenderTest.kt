package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NextChordRecommenderTest {

    private val Chord.key get() = root.pitchClass to kind

    @Test
    fun `어떤 화음에서 시작해 아무렇게나 이어도 새로 갈 곳이 늘 있다`() {
        val random = Random(seed = 1)
        ChordKind.entries.forEach { first ->
            var progression = ChordProgression(first)
            repeat(10) {
                val last = progression.links.last().chord
                val nexts = recommendNextChords(progression)

                assertTrue("$progression", nexts.isNotEmpty())
                assertTrue("$progression", nexts.none { it.chord.key == last.key })
                assertEquals("$progression", nexts.distinctBy { it.chord.key }, nexts)
                progression += nexts.random(random)
            }
        }
    }

    @Test
    fun `장3화음과 단3화음 다음에는 어느 느낌으로든 이을 수 있다`() {
        listOf(ChordKind.MAJOR, ChordKind.MINOR).forEach { first ->
            val feelings = recommendNextChords(ChordProgression(first)).flatMap { it.move!!.impression.feelings }.toSet()

            assertEquals("$first", ChordFeeling.entries.toSet(), feelings)
        }
    }

    @Test
    fun `추천을 따라 이은 화음은 화음만 나열해도 같은 길로 읽힌다`() {
        val home = ChordProgression(ChordKind.MAJOR)
        recommendNextChords(home).map { home + it }.forEach { followed ->
            assertEquals(followed, progressionOf(followed.links.map { it.chord }))
        }
    }

    @Test
    fun `떠난 뒤에는 처음 화음으로 돌아가는 길을 맨 먼저 권한다`() {
        val home = ChordProgression(ChordKind.MAJOR)
        recommendNextChords(home).forEach { away ->
            assertEquals("$away", home.links.first().chord.key, recommendNextChords(home + away).first().chord.key)
        }
    }
}
