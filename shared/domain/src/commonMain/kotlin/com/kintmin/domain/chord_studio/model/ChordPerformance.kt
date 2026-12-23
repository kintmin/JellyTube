package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyScore

/** 화음 [chordCount] 개를 [ticksPerChord] 씩 치는 악보. */
data class ChordPerformance(val score: MelodyScore, val ticksPerChord: Int, val chordCount: Int) {

    fun chordIndexAt(ms: Long): Int = (score.tickAt(ms) / ticksPerChord).coerceAtMost(chordCount - 1)
}
