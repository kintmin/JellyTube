package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ProgressionEditorTest {

    private class Edit(val before: ChordProgression, val index: Int, val after: ChordProgression)

    private val ChordProgression.length: Int get() = links.sumOf { it.halves }

    private fun Random.nextChord() = Chord(PitchName.COMMON.random(this), ChordKind.entries.random(this))

    private fun Random.edited(progression: ChordProgression, index: Int): ChordProgression? = when (nextInt(5)) {
        0 -> progression.replacing(index, nextChord())
        1 -> progression.splitting(index)?.replacing(index + 1, nextChord())
        2 -> progression.removing(index)
        3 -> progression.moving(index, to = index + listOf(-1, 1).random(this))
        else -> progression.lengthening(index, halves = listOf(-1, 1).random(this))
    }

    /** 흐름마다 아무 화음이나 골라 거듭 고친 것. */
    private val edits: List<Edit> = Random(seed = 1).let { random ->
        val flows = ThemeFlow.entries.map { it.progression } + POSSIBLE_PROGRESSIONS.filterIndexed { index, _ -> index % 5 == 0 }
        flows.map { it.after(preceding = listOf(random.nextChord()).filter { random.nextBoolean() }) }.flatMap { flow ->
            generateSequence(Edit(flow, index = 0, after = flow)) { last ->
                val index = last.after.links.indices.random(random)
                Edit(last.after, index, after = random.edited(last.after, index) ?: last.after)
            }.drop(1).take(40)
        }
    }

    @Test
    fun `길어지고 짧아지는 곳은 끝뿐이고, 언제나 칸을 채운 채로 끝난다`() = edits.forEach { edit ->
        val name = "${edit.before} ${edit.index}번째"

        if (edit.index != edit.before.links.lastIndex) assertEquals(name, edit.before.length, edit.after.length)
        assertEquals(name, 0, edit.after.length % 2)
        assertTrue(name, edit.after.links.all { it.halves > 0 })
    }

    @Test
    fun `어떻게 고쳐도 조는 그대로고, 넘어가는 길의 이름은 바뀐 앞 화음을 따른다`() = edits.forEach { edit ->
        assertEquals(edit.before.home, edit.after.home)
        assertEquals(progressionOf(edit.after.chords, edit.after.preceding).links.map { it.move }, edit.after.links.map { it.move })
    }

    @Test
    fun `끼운 화음을 빼면 처음과 같다`() = ThemeFlow.entries.map { it.progression }.forEach { flow ->
        flow.links.indices.forEach { index ->
            val inserted = checkNotNull(flow.splitting(index)).replacing(index + 1, Chord(PitchName.COMMON[6], ChordKind.MAJOR))

            assertEquals(flow.chords.size + 1, inserted.chords.size)
            assertEquals(flow, inserted.removing(index + 1))
        }
    }

    @Test
    fun `곡의 처음으로 돌아가는 자리까지 덜어 내면 거기 다시 이은 화음은 돌아간 것이 아니다`() {
        val flow = ThemeFlow.entries.first().progression
        val returned = flow.copy(links = flow.links + flow.links.take(2), returns = setOf(flow.links.size))

        val shortened = checkNotNull(returned.removing(returned.links.lastIndex))
        assertEquals(returned.returns, shortened.returns)
        assertEquals(emptySet<Int>(), checkNotNull(shortened.removing(shortened.links.lastIndex)).returns)
    }

    @Test
    fun `반 칸짜리는 더 나누지 못하고, 하나뿐이면 빼지 못하고, 이웃을 없앨 만큼 늘이지 못한다`() {
        val flow = ThemeFlow.entries.first().progression
        val halved = checkNotNull(flow.splitting(0))

        assertNull(halved.splitting(0))
        assertNull(halved.lengthening(0, halves = 1))
        assertNull(halved.lengthening(0, halves = -1))
        assertNull(flow.take(1).removing(0))
        assertNull(flow.moving(0, to = -1))
        assertNull(flow.moving(flow.links.lastIndex, to = flow.links.size))
    }
}
