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
    val front = link.halves - halves
    val stretch = (link.stretch - front).coerceAtLeast(0)
    val parts = listOf(
        link.copy(halves = front, stretch = link.stretch - stretch),
        link.copy(halves = halves, direction = null, stretch = stretch),
    )
    return editedTo(links.take(index) + parts + links.drop(index + 1))
}

/**
 * [index] 번째 화음을 뺀 것. 그 시간은 앞 화음이, 첫 화음을 뺐으면 다음 화음이 이어받는다. 끝 화음을 뺐으면 그만큼 짧아지되, 앞 화음의
 * 칸을 나눠 쓰던 것이면 앞 화음이 도로 이어받는다. 하나뿐이면 null 이다.
 */
fun ChordProgression.removing(index: Int): ChordProgression? {
    if (links.size == 1) return null
    val removed = links[index]
    val isSharingSlot = removed.halves == 1 && links.take(index).sumOf { it.halves } % HALVES_IN_SLOT == 1
    val rest = if (index < links.lastIndex || isSharingSlot) {
        links.changing(if (index == 0) 1 else index - 1) {
            it.copy(halves = it.halves + removed.halves, stretch = it.stretch + removed.stretch)
        }
    } else {
        links
    }
    return editedTo(rest.take(index) + rest.drop(index + 1))
}

/** [index] 번째 화음을 [to] 번째로 옮긴 것. 화음마다의 길이는 그대로다. 옮길 자리가 없으면 null 이다. */
fun ChordProgression.moving(index: Int, to: Int): ChordProgression? {
    if (to !in links.indices) return null
    val others = links.take(index) + links.drop(index + 1)
    return editedTo(others.take(to) + links[index] + others.drop(to))
}

/**
 * [index] 번째 화음만 [halves] 만큼 늘인 것. 뒤는 그만큼 밀린다. [keepsRest] 면 뒤를 제자리에 두고 다음 화음이 그만큼 준다. 그럴 수
 * 없으면 null 이다.
 */
fun ChordProgression.lengthening(index: Int, halves: Int, keepsRest: Boolean): ChordProgression? {
    val lengthened = links.lengthening(index, by = halves)
    val changed = if (keepsRest && index < links.lastIndex) lengthened.lengthening(index + 1, by = -halves) else lengthened
    return if (changed.all { it.halves > 0 }) copy(returns = returnsAfterMoving(changed)).editedTo(changed) else null
}

/** 길이만 바뀐 [moved] 에서 곡의 처음으로 돌아가는 때. 밀리거나 당겨져도 돌아가던 화음에서 돌아간다. */
private fun ChordProgression.returnsAfterMoving(moved: List<LinkedChord>): Set<Int> {
    val (starts, movedStarts) = listOf(links, moved).map { it.runningFold(0) { start, link -> start + link.halves } }
    return returns.map { half ->
        val index = starts.indexOfLast { it <= half }
        movedStarts[index] + minOf(half - starts[index], moved[index].halves - 1)
    }.toSet()
}

/** 조를 붙박지 않으면 첫 화음을 바꿀 때 으뜸음까지 바뀌어, 고른 멜로디가 통째로 옮겨진다. */
private fun ChordProgression.editedTo(links: List<LinkedChord>): ChordProgression = copy(links = links, tonality = home)
    .run { copy(returns = returns.filter { it < halves }.toSet()) }
    .withMoves()

private fun List<LinkedChord>.lengthening(index: Int, by: Int): List<LinkedChord> =
    changing(index) { it.copy(halves = it.halves + by, stretch = it.stretch + by) }

private fun List<LinkedChord>.changing(index: Int, change: (LinkedChord) -> LinkedChord): List<LinkedChord> =
    mapIndexed { at, link -> if (at == index) change(link) else link }
