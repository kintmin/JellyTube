package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyScore

/** 화음을 치는 악보. [cues] 는 시작 순서다. */
data class ChordPerformance(val score: MelodyScore, val cues: List<ChordCue>) {

    /** 화음이 시작하는 시각은 밀리초 아래를 버린 값이라, 그만큼 더하지 않으면 앞 화음으로 읽힌다. */
    fun chordIndexAt(ms: Long): Int = cues.last { it.startTick <= score.tickAt(ms + 1) }.chordIndex
}
