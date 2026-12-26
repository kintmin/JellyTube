package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 앞뒤 화음이 이만큼은 울려야 이어지는 것으로 들린다. */
private const val NEIGHBOR_TICKS = 2 * MelodyNote.TICKS_PER_BEAT

/** 화음을 치는 악보. [cues] 는 시작 순서다. */
data class ChordPerformance(val score: MelodyScore, val cues: List<ChordCue>) {

    /** 첫 화음보다 앞이면 null 이다. 화음이 시작하는 시각은 밀리초 아래를 버린 값이라, 그만큼 더하지 않으면 앞 화음으로 읽힌다. */
    fun chordIndexAt(ms: Long): Int? = cues.lastOrNull { it.startTick <= score.tickAt(ms + 1) }?.chordIndex

    /** [index] 번째 화음으로 넘어오는 것부터 들으려면 시작할 자리. */
    fun startTickInto(index: Int): Int {
        val entry = cues.firstOrNull { it.chordIndex == index } ?: cues.first()
        return (cues.lastOrNull { it.startTick <= entry.startTick - NEIGHBOR_TICKS } ?: cues.first()).startTick
    }

    /** [index] 번째 화음에서 넘어간 것까지 들으려면 멈출 자리. 끝까지 들어야 하면 null 이다. */
    fun endTickOutOf(index: Int): Int? {
        val exit = cues.dropWhile { it.chordIndex != index }.firstOrNull { it.chordIndex != index } ?: return null
        return cues.firstOrNull { it.startTick >= exit.startTick + NEIGHBOR_TICKS }?.startTick
    }
}
