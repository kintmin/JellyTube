package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val LOWEST_KEY = 36
internal const val HIGHEST_KEY = 96
internal const val MIDDLE_C = 60

/**
 * 이은 화음의 [link] 번째가 [slot] 번째 칸에 놓인 것. 칸은 치는 방식이 화음 하나에 쓰는 만큼이고, 한 칸을 둘이 나눠 쓰면 뒤의 것이
 * [isLater] 다. [isApproach] 는 이 화음으로 넘어가느라 바로 앞에 끼운 것이다. [isReturn] 은 곡의 처음으로 돌아가는 화음인가고,
 * [endsHalfway] 는 칸의 가운데에서 그치는 끝 화음인가다.
 */
internal data class ChordSource(
    val link: Int,
    val slot: Int = link,
    val isLater: Boolean = false,
    val isApproach: Boolean = false,
    val isReturn: Boolean = false,
    val endsHalfway: Boolean = false,
)

/**
 * 이은 화음의 한 자리. 음은 모두 건반 번호다. [length] 는 그대로 울릴 때의 길이다. [tones] 는 이 화음에 드는 음의 종류로, 보이싱이
 * 음을 덜어 내거나 빌려 와도 그대로다. [root] 는 근음의 종류고, 분수 화음에서는 베이스와 다르다.
 */
internal class ChordVoices(
    val keys: VoicedKeys,
    val source: ChordSource,
    val length: Int,
    val tones: Set<Int> = keys.pitchClasses,
    val root: Int = keys.bass % SEMITONES_PER_OCTAVE,
) {

    val bass: Int get() = keys.bass
    val upper: List<Int> get() = keys.upper

    /** 가락이 되는 맨 윗소리. */
    val top: Int get() = upper.last()

    /** 가락 아래의 속소리. */
    val inner: List<Int> get() = upper.dropLast(1).ifEmpty { upper }

    val pitchClasses: Set<Int> = keys.pitchClasses

    /** 근음에서 잰 화음음. */
    val intervals: List<Int> = pitchClasses.map { (it - root).mod(SEMITONES_PER_OCTAVE) }.sorted()

    /** 가장 낮은 옥타브로 내린 베이스. 옥타브로 뛰거나 화음이 바뀌어도 머무는 베이스가 윗소리와 겹치지 않는다. */
    val lowBass: Int = bass.inOctaveFrom(LOWEST_KEY)

    /** [lowBass] 위의 5도와 그 한 옥타브 위의 3도. */
    val lowFifth: Int get() = lowBass + tones.fifthAbove(bass, root)
    val lowTenth: Int get() = lowBass + SEMITONES_PER_OCTAVE + tones.thirdAbove(bass, root)

    operator fun contains(key: Int): Boolean = key % SEMITONES_PER_OCTAVE in pitchClasses

    fun transposedBy(semitones: Int) = ChordVoices(
        keys = VoicedKeys(bass + semitones, upper.map { it + semitones }),
        source = source,
        length = length,
        tones = tones.map { (it + semitones).mod(SEMITONES_PER_OCTAVE) }.toSet(),
        root = (root + semitones).mod(SEMITONES_PER_OCTAVE),
    )

    /** [from] 부터 건반 끝까지의 화음음 전부. 가락을 만들 수 있게 적어도 [count] 개는 담는다. */
    fun ladder(from: Int, count: Int = 4): List<Int> {
        val all = (LOWEST_KEY..HIGHEST_KEY).filter { it in this }
        return all.takeLast(all.count { it >= from }.coerceAtLeast(count))
    }

    /** 속소리 위로 이어지는 화음음. 속소리가 높으면 올라갈 데가 남도록 낮춰 시작한다. */
    fun melodyLadder(count: Int = 4): List<Int> = ladder(from = (inner.last() + 1).coerceAtMost(HIGHEST_MELODY_START), count)

    private companion object {
        const val HIGHEST_MELODY_START = 79
    }
}

/** [bass] 에서 위로 잰 화음음을 낮은 것부터. */
private fun Set<Int>.above(bass: Int): List<Int> = map { (it - bass).mod(SEMITONES_PER_OCTAVE) }.filter { it > 0 }.sorted()

/**
 * 화음음 가운데 [bass] 위에서 5도 구실을 하는 것까지의 거리. 5도가 없는 화음은 완전5도로 받친다. 베이스가 [root] 가 아니면 5도에
 * 가까운 화음음을 쓰되, 트라이톤으로 벌어지면 받쳐 주지 못한다.
 */
internal fun Set<Int>.fifthAbove(bass: Int, root: Int): Int {
    val above = above(bass)
    if (bass.isSameNoteAs(root)) return listOf(7, 6, 8).firstOrNull { it in above } ?: 7
    return (above - 6).ifEmpty { above }.minBy { abs(it - 7) }
}

/** 화음음 가운데 [bass] 위에서 3도 구실을 하는 것까지의 거리. 그 자리를 대신하는 음도 없으면 5도를 쓴다. */
internal fun Set<Int>.thirdAbove(bass: Int, root: Int): Int {
    val fifth = fifthAbove(bass, root)
    val above = above(bass) - fifth
    return listOf(4, 3, 5, 2, 9, 8).firstOrNull { it in above } ?: fifth
}

internal fun Int.isSameNoteAs(other: Int): Boolean = (this - other) % SEMITONES_PER_OCTAVE == 0

/** 같은 이름의 음을 [lowest] 부터 한 옥타브 안에서 찾는다. */
internal fun Int.inOctaveFrom(lowest: Int): Int = lowest + (this - lowest).mod(SEMITONES_PER_OCTAVE)

/** [lowest] 보다 낮으면 그 위로 옥타브를 올린다. */
internal fun Int.raisedTo(lowest: Int): Int = maxOf(this, inOctaveFrom(lowest))

/** 건반을 벗어나면 옥타브를 옮겨 그 끝 옥타브에 둔다. */
internal fun Int.onKeyboard(): Int = if (this > HIGHEST_KEY) inOctaveFrom(HIGHEST_KEY - SEMITONES_PER_OCTAVE + 1) else raisedTo(LOWEST_KEY)

internal fun Int.belowMiddleC(): Int = if (this < MIDDLE_C) this else inOctaveFrom(MIDDLE_C - SEMITONES_PER_OCTAVE)

/** 양 끝을 남기고 고르게 솎는다. */
internal fun List<Int>.thinTo(count: Int): List<Int> = if (size <= count) this else spreadTo(count)

/** 양 끝을 지키며 [count] 개로 고르게 줄이거나 늘린다. */
internal fun List<Int>.spreadTo(count: Int): List<Int> =
    if (count == 1) takeLast(1) else List(count) { this[(it * lastIndex / (count - 1).toDouble()).roundToInt()] }
