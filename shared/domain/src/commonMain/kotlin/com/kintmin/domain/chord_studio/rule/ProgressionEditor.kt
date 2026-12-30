package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.LinkedChord.Companion.HALVES_IN_SLOT
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.musictheory.Chord

/** [index] 번째 화음을 [chord] 로 바꾸고 [direction] 쪽에 놓은 것. */
fun ChordProgression.replacing(
    index: Int,
    chord: Chord,
    direction: SoundDirection? = links[index].direction,
): ChordProgression = editedTo(links.changing(index) { it.copy(chord = chord, direction = direction) })

/** [index] 번째 화음을 둘로 나눈 것. 뒤의 것을 바꾸면 화음을 하나 끼운 것이 된다. 더 나눌 수 없으면 null 이다. */
fun ChordProgression.splitting(index: Int): ChordProgression? {
    val link = links[index]
    val halves = link.halves / 2
    if (halves == 0) return null
    val parts = listOf(link.copy(halves = link.halves - halves), link.copy(halves = halves, direction = null))
    return editedTo(links.take(index) + parts + links.drop(index + 1))
}

/**
 * [index] 번째 화음을 뺀 것. 그 시간은 앞 화음이, 첫 화음을 뺐으면 다음 화음이 이어받고, 끝 화음을 뺐으면 그만큼 짧아진다. 하나뿐이면
 * null 이다.
 */
fun ChordProgression.removing(index: Int): ChordProgression? {
    if (links.size == 1) return null
    val halvesLeftOver = links.take(index).sumOf { it.halves } % HALVES_IN_SLOT
    val lengthened = links.lengthening(
        index = if (index == 0) 1 else index - 1,
        by = if (index == links.lastIndex) halvesLeftOver else links[index].halves,
    )
    return editedTo(lengthened.take(index) + lengthened.drop(index + 1))
}

/** [index] 번째 화음을 [to] 번째로 옮긴 것. 화음마다의 길이는 그대로다. 옮길 자리가 없으면 null 이다. */
fun ChordProgression.moving(index: Int, to: Int): ChordProgression? {
    if (to !in links.indices) return null
    val others = links.take(index) + links.drop(index + 1)
    return editedTo(others.take(to) + links[index] + others.drop(to))
}

/**
 * [index] 번째 화음만 [halves] 만큼 늘인 것. 뒤는 그만큼 밀리고, 끝 화음은 칸을 채우며 늘어난다. [keepsRest] 면 뒤를 제자리에 두고
 * 다음 화음이 그만큼 준다. 그럴 수 없으면 null 이다.
 */
fun ChordProgression.lengthening(index: Int, halves: Int, keepsRest: Boolean): ChordProgression? {
    val changed = when {
        index == links.lastIndex -> filledLinks.lengthening(index, by = halves * HALVES_IN_SLOT)
        keepsRest -> links.lengthening(index, by = halves).lengthening(index + 1, by = -halves)
        else -> links.lengthening(index, by = halves)
    }
    return if (changed.all { it.halves > 0 }) copy(returns = returnsAfterMoving(changed)).editedTo(changed) else null
}

/** 길이만 바뀐 [moved] 에서 곡의 처음으로 돌아가는 칸. 밀리거나 당겨져도 돌아가던 화음에서 돌아간다. */
private fun ChordProgression.returnsAfterMoving(moved: List<LinkedChord>): Set<Int> {
    val (starts, movedStarts) = listOf(links, moved).map { it.runningFold(0) { start, link -> start + link.halves } }
    return returns.map { slot ->
        val index = starts.indexOfLast { it <= slot * HALVES_IN_SLOT }
        (movedStarts[index] + 1) / HALVES_IN_SLOT
    }.toSet()
}

/** 조를 붙박지 않으면 첫 화음을 바꿀 때 으뜸음까지 바뀌어, 고른 멜로디가 통째로 옮겨진다. */
private fun ChordProgression.editedTo(links: List<LinkedChord>): ChordProgression = copy(links = links, tonality = home)
    .run { copy(returns = returns.filter { it < slotCount }.toSet()) }
    .withMoves()

private fun List<LinkedChord>.lengthening(index: Int, by: Int): List<LinkedChord> = changing(index) { it.copy(halves = it.halves + by) }

private fun List<LinkedChord>.changing(index: Int, change: (LinkedChord) -> LinkedChord): List<LinkedChord> =
    mapIndexed { at, link -> if (at == index) change(link) else link }
