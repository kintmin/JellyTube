package com.kintmin.domain.ear_training.model

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore

/**
 * [leadInMs] 전까지는 도나 박을 알려 주는 소리이고 그 뒤가 문제다. [countInBars] 는 예비 박만 울리는 마디로 0부터 센다.
 * [countedBeats] 는 울리는 동안 함께 셀 박으로, 답을 알려 주므로 문제에는 두지 않는다.
 */
data class EarTestSound(
    val score: MelodyScore,
    val leadInMs: Long,
    val countInBars: List<Int> = emptyList(),
    val countedBeats: List<CountedBeat> = emptyList(),
) {

    /** [positionMs] 에서 센 예비 박의 남은 수. 예비 박이 끝나고 문제가 시작하는 박이면 0, 그 밖에는 null 이다. */
    fun countdownAt(positionMs: Long): Int? {
        val beat = score.tickAt(positionMs) / MelodyNote.TICKS_PER_BEAT
        return countInBars.map { (it + 1) * score.beatsPerBar - beat }.firstOrNull { it in 0..score.beatsPerBar }
    }

    /** [positionMs] 에서 세고 있는 박. 셀 박이 없거나 다 센 뒤면 null 이다. */
    fun countedBeatAt(positionMs: Long): CountedBeat? =
        countedBeats.lastOrNull { it.startTick <= score.tickAt(positionMs) }.takeIf { positionMs < score.endMs }
}
