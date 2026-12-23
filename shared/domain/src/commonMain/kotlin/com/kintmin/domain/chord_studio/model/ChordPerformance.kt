package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyScore

/** 화음을 치는 악보. [cues] 는 시작 순서다. */
data class ChordPerformance(val score: MelodyScore, val cues: List<ChordCue>) {

    fun chordIndexAt(ms: Long): Int = cues.last { it.startTick <= score.tickAt(ms) }.chordIndex
}
