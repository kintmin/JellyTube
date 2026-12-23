package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch

/** [sample] 을 치는 악보. 화음마다 [ticksPerChord] 만큼 이어진다. */
data class ChordPerformance(val sample: ChordSample, val score: MelodyScore, val ticksPerChord: Int) {

    fun chordAt(ms: Long): List<Pitch> =
        sample.chords.getOrElse(score.tickAt(ms) / ticksPerChord) { sample.chords.last() }
}
