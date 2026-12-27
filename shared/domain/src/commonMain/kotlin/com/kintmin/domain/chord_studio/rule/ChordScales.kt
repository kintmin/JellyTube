package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.MAJOR_SCALES
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/**
 * [tones] 로 된 화음이 울리는 동안의 음계. [scale] 에 없는 화음음은 그 반음 옆의 음을 밀어내고 들어간다. 양옆에 하나씩 있으면
 * 반음이 잇달아 붙지 않는 쪽, 어느 장음계와 더 닮은 쪽, 근음 위의 4도와 2도가 남는 쪽을 차례로 고른다.
 */
internal fun scaleOver(root: Int, tones: Set<Int>, scale: Set<Int>): Set<Int> {
    fun Set<Int>.has(note: Int) = note.mod(SEMITONES_PER_OCTAVE) in this
    val ways = (tones - scale).fold(listOf(scale)) { ways, tone ->
        ways.flatMap { way ->
            listOf(tone - 1, tone + 1).filter { way.has(it) && !tones.has(it) }
                .map { way - it.mod(SEMITONES_PER_OCTAVE) + tone }
                .ifEmpty { listOf(way + tone) }
        }
    }
    return ways.minWith(
        compareBy(
            { way -> way.count { way.has(it + 1) && way.has(it + 2) } },
            { way -> -MAJOR_SCALES.maxOf { major -> way.count { it in major } } },
            { way -> !way.has(root + 5) },
            { way -> !way.has(root + 2) },
        ),
    )
}
