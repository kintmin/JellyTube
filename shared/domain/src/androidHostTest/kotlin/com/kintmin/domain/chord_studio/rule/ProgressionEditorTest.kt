package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.melody_studio.model.MelodyInstrument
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
        else -> progression.lengthening(index, halves = listOf(-1, 1).random(this), keepsRest = true)
    }

    /** 흐름마다 아무 화음이나 골라 거듭 고친 것. */
    private val edits: List<Edit> = Random(seed = 1).let { random ->
        val starts = ThemeFlow.entries.map { it.progression } + POSSIBLE_PROGRESSIONS.filterIndexed { index, _ -> index % 5 == 0 }
        starts.map { it.after(preceding = listOf(random.nextChord()).filter { random.nextBoolean() }) }.flatMap { flow ->
            generateSequence(Edit(flow, index = 0, after = flow)) { last ->
                val index = last.after.links.indices.random(random)
                Edit(last.after, index, after = random.edited(last.after, index) ?: last.after)
            }.drop(1).take(40)
        }
    }

    @Test
    fun `뒤를 제자리에 두고 고치면 길어지고 짧아지는 곳은 끝뿐이다`() = edits.forEach { edit ->
        val name = "${edit.before} ${edit.index}번째"

        if (edit.index != edit.before.links.lastIndex) assertEquals(name, edit.before.length, edit.after.length)
        assertTrue(name, edit.after.links.all { it.halves > 0 })
    }

    @Test
    fun `어떻게 고쳐도 조는 그대로고, 넘어가는 길의 이름은 바뀐 앞 화음을 따른다`() = edits.forEach { edit ->
        assertEquals(edit.before.home, edit.after.home)
        assertEquals(progressionOf(edit.after.chords, edit.after.preceding).links.map { it.move }, edit.after.links.map { it.move })
    }

    private val flows = ThemeFlow.entries.map { it.progression }

    @Test
    fun `길이를 바꾸면 그 화음만 달라지고 뒤는 제 길이대로 밀리며, 거꾸로 바꾸면 처음과 같다`() = flows.forEach { flow ->
        flow.links.indices.forEach { index ->
            val once = checkNotNull(flow.lengthening(index, halves = 1, keepsRest = false))
            val twice = checkNotNull(once.lengthening(index, halves = 1, keepsRest = false))

            assertEquals(flow.links.map { it.chord }, twice.links.map { it.chord })
            assertEquals(flow.links.mapIndexed { at, it -> it.halves + if (at == index) 2 else 0 }, twice.links.map { it.halves })
            assertEquals(once, twice.lengthening(index, halves = -1, keepsRest = false))
            assertEquals(flow.links, once.lengthening(index, halves = -1, keepsRest = false)?.links)
        }
    }

    /** 화음마다 놓인 건반. */
    private val ChordProgression.keys: List<List<Int>>
        get() = voicedProgressionOf(ChordSample.Linked(this)).chords.distinctBy { it.source.link }.map { it.keys.all }

    @Test
    fun `길이를 바꿔도 어느 화음의 음도 달라지지 않는다`() = (flows + POSSIBLE_PROGRESSIONS).forEach { progression ->
        progression.links.indices.forEach { index ->
            listOf(-1, 1, 2, 3).forEach { halves ->
                listOf(true, false).forEach { keepsRest ->
                    val changed = progression.lengthening(index, halves, keepsRest)
                    if (changed != null) assertEquals("$progression $index $halves", progression.keys, changed.keys)
                }
            }
        }
    }

    @Test
    fun `끝 화음도 반으로 줄고, 뒤에 이은 화음은 거기서 바로 시작한다`() = flows.forEach { flow ->
        val shortened = checkNotNull(flow.lengthening(flow.links.lastIndex, halves = -1, keepsRest = false))
        fun performed(progression: ChordProgression) =
            performChords(ChordSample.Linked(progression), ChordPattern.BLOCK, MelodyInstrument.LEAD).score.chordSections.single()

        val following = performed(shortened + flow.links.first()).cues.first { it.chordIndex == shortened.links.size }
        assertEquals(performed(shortened).lengthTick, following.startTick)
        assertEquals(performed(flow).lengthTick - performed(flow.take(1)).lengthTick / 2, performed(shortened).lengthTick)
    }

    @Test
    fun `앞 화음이 길어지거나 짧아져도 곡의 처음으로 돌아가던 화음에서 돌아간다`() = flows.forEach { flow ->
        val returned = flow.copy(links = flow.links + flow.links.take(2), returns = setOf(flow.length))
        listOf(listOf(-1), listOf(1), listOf(1, 1), listOf(1, 1, 1), listOf(1, 1, -1)).forEach { steps ->
            val moved = steps.fold(returned) { it, halves -> checkNotNull(it.lengthening(0, halves, keepsRest = false)) }

            val returning = voicedProgressionOf(ChordSample.Linked(moved)).chords.filter { it.source.isReturn }.map { it.source.link }
            assertEquals("$steps", listOf(flow.links.size), returning)
        }
    }

    /** 처음의 화음이 반 칸짜리라, 앞이 반 칸 밀리면 돌아가는 화음이 칸의 뒤 절반에만 든다. */
    @Test
    fun `돌아가는 화음이 칸의 가운데로 밀려도 길이를 되돌리면 제자리에서 돌아간다`() = flows.forEach { flow ->
        val opening = flow.copy(links = flow.links.mapIndexed { index, link -> if (index == 0) link.copy(halves = 1) else link })
        val returned = opening.copy(links = opening.links + opening.links, returns = setOf(opening.length))
        opening.links.indices.forEach { index ->
            listOf(1, 2, 3).forEach { halves ->
                val pushed = checkNotNull(returned.lengthening(index, halves, keepsRest = false))

                assertEquals("$index $halves", setOf(opening.length + halves), pushed.returns)
                assertEquals("$index $halves", returned.returns, pushed.lengthening(index, -halves, keepsRest = false)?.returns)
            }
        }
    }

    @Test
    fun `끼운 화음을 빼면 처음과 같다`() = flows.forEach { flow ->
        flow.links.indices.forEach { index ->
            // 끝 화음을 빼면 그만큼 짧아지므로, 한 칸을 나눠 쓰던 것만 돌아온다.
            (if (index < flow.links.lastIndex) listOf(0, 1, 2, 4) else listOf(0)).forEach { halves ->
                val stretched = checkNotNull(flow.lengthening(index, halves, keepsRest = false))
                val inserted = checkNotNull(stretched.splitting(index)).replacing(index + 1, Chord(PitchName.COMMON[6], ChordKind.MAJOR))

                assertEquals(flow.chords.size + 1, inserted.chords.size)
                assertEquals("$index $halves", stretched.links, inserted.removing(index + 1)?.links)
            }
        }
    }

    @Test
    fun `끝 화음을 빼도 앞에서 줄여 둔 화음은 길어지지 않는다`() = flows.forEach { flow ->
        val last = flow.links.lastIndex
        val shortened = checkNotNull(flow.lengthening(last - 1, halves = -1, keepsRest = false))

        assertEquals(shortened.links.dropLast(1), shortened.removing(last)?.links)
    }

    @Test
    fun `곡의 처음으로 돌아가는 자리까지 덜어 내면 거기 다시 이은 화음은 돌아간 것이 아니다`() {
        val flow = ThemeFlow.entries.first().progression
        val returned = flow.copy(links = flow.links + flow.links.take(2), returns = setOf(flow.length))

        val shortened = checkNotNull(returned.removing(returned.links.lastIndex))
        assertEquals(returned.returns, shortened.returns)
        assertEquals(emptySet<Int>(), checkNotNull(shortened.removing(shortened.links.lastIndex)).returns)
    }

    @Test
    fun `반 칸짜리는 더 나누지 못하고, 하나뿐이면 빼지 못하고, 이웃을 없앨 만큼 늘이지 못한다`() {
        val flow = ThemeFlow.entries.first().progression
        val halved = checkNotNull(flow.splitting(0))

        assertNull(halved.splitting(0))
        assertNull(halved.lengthening(0, halves = 1, keepsRest = true))
        listOf(true, false).forEach { assertNull(halved.lengthening(0, halves = -1, keepsRest = it)) }
        assertNull(flow.take(1).removing(0))
        assertNull(flow.moving(0, to = -1))
        assertNull(flow.moving(flow.links.lastIndex, to = flow.links.size))
    }
}
