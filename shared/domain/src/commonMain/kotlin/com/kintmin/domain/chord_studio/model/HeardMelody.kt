package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Interval.Companion.AUGMENTED_FIFTH
import com.kintmin.musictheory.MAJOR_SCALES
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 만들던 곡에서 음의 종류마다 울리는 길이. [under] 는 화음이 울리는 동안의 것이고 [whole] 은 곡 전체의 것이다. */
data class HeardMelody(val under: Map<Int, Int>, val whole: Map<Int, Int>) {
    /** 곡의 음을 가장 많이 담는 장음계를 으뜸음마다. 음이 몇 가지뿐이면 여럿일 수 있다. 나란한 단조의 이끔음은 곡이 부를 때만 든다. */
    val scales: Map<Int, Set<Int>> by lazy {
        val covered = MAJOR_SCALES.map { scale -> whole.filterKeys { it in scale }.values.sum() }
        MAJOR_SCALES.withIndex()
            .filter { (tonic, _) -> covered[tonic] == covered.max() }
            .associate { (tonic, scale) ->
                val leadingToneOfMinor = (tonic + AUGMENTED_FIFTH.semitones) % SEMITONES_PER_OCTAVE
                tonic to if (leadingToneOfMinor in whole) scale + leadingToneOfMinor else scale
            }
    }
}
