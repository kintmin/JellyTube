package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.rule.ChipSynth
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.roundToInt

internal const val LOWEST_KEY = 36
internal const val HIGHEST_KEY = 96
internal const val MIDDLE_C = 60

/**
 * 화음 하나를 저음과 윗소리로 나눈 것. 음은 모두 건반 번호다. [source] 는 이은 화음 가운데 몇째에서 왔는지, [length] 는
 * 그대로 울릴 때의 길이다.
 */
internal class ChordVoices(keys: List<Int>, val source: Int, val length: Int) {

    val keys: List<Int> = keys.distinct().sorted()

    val pitchClasses: Set<Int> = keys.map { it % SEMITONES_PER_OCTAVE }.toSet()

    /** 화음이 가온다보다 위에서 시작하면 저음을 아래에 덧붙인다. */
    val bass: Int = this.keys.first().belowMiddleC()

    /** 저음을 뺀 나머지. 저음까지 합쳐 신스가 한꺼번에 내는 소리 수를 넘지 않는다. */
    val upper: List<Int> = (this.keys - bass)
        .let { rest -> if (rest.size > MAX_UPPER) rest.filterNot { it.isSameNoteAs(bass) } else rest }
        .thinTo(MAX_UPPER)

    val full: List<Int> get() = listOf(bass) + upper
    val top: Int get() = upper.last()
    val lowBass: Int = bass.inOctaveFrom(LOWEST_KEY)

    val intervals: List<Int> = pitchClasses.map { (it - bass).mod(SEMITONES_PER_OCTAVE) }.sorted()

    /** 저음 위의 5도. 화음에 완전5도가 없으면 그 화음의 5도를 따른다. */
    val lowFifth: Int get() = lowBass + (listOf(7, 6, 8).firstOrNull { it in intervals } ?: 7)

    /** 저음부터 [count] 개. 모자라면 위로 잇고 [highest] 에 닿으면 아래로 잇는다. */
    fun tones(count: Int, highest: Int = HIGHEST_KEY): List<Int> {
        val picked = listOf(bass) + upper.thinTo(count - 1)
        val more = ((picked.last() + 1..highest) + (picked.last() - 1 downTo LOWEST_KEY))
            .filter { key -> key !in picked && upper.any { it.isSameNoteAs(key) } }
        return (picked + more.take(count - picked.size)).sorted()
    }

    /** [from] 부터 건반 끝까지의 화음음 전부. 가락을 만들 수 있게 적어도 넷은 담는다. */
    fun ladder(from: Int): List<Int> {
        val all = (LOWEST_KEY..HIGHEST_KEY).filter { it % SEMITONES_PER_OCTAVE in pitchClasses }
        return all.takeLast(all.count { it >= from }.coerceAtLeast(4))
    }

    /** 맨 위 음에서 위로 이어지는 화음음. 맨 위 음이 너무 높으면 올라갈 데가 남도록 낮춰 시작한다. */
    val melodyLadder: List<Int> get() = ladder(from = top.coerceAtMost(HIGHEST_MELODY_START))

    private companion object {
        const val MAX_UPPER = ChipSynth.VOICE_COUNT - 1
        const val HIGHEST_MELODY_START = 79
    }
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
