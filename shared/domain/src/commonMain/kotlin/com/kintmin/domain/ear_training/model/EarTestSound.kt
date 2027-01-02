package com.kintmin.domain.ear_training.model

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore

/**
 * [leadInMs] 전까지는 도나 박을 알려 주는 소리이고 그 뒤가 문제다. [countInBars] 는 예비 박만 울리는 마디로 0부터 센다.
 * [countedBeats] 는 울리는 동안 함께 셀 박으로, 답을 알려 주므로 문제에는 두지 않는다. [steps] 는 울리는 차례이고,
 * [cellTick] 은 칸에 옮겨 찍는 문제에서 한 칸의 길이다.
 */
data class EarTestSound(
    val score: MelodyScore,
    val leadInMs: Long,
    val countInBars: List<Int> = emptyList(),
    val countedBeats: List<CountedBeat> = emptyList(),
    val steps: List<TimedStep> = emptyList(),
    val cellTick: Int? = null,
) {

    /** [positionMs] 에서 센 예비 박의 남은 수. 예비 박이 끝나고 문제가 시작하는 박이면 0, 그 밖에는 null 이다. */
    fun countdownAt(positionMs: Long): Int? {
        val beat = score.tickAt(positionMs) / MelodyNote.TICKS_PER_BEAT
        return countInBars.map { (it + 1) * score.beatsPerBar - beat }.firstOrNull { it in 0..score.beatsPerBar }
    }

    /** [positionMs] 에서 세고 있는 박. 셀 박이 없거나 다 센 뒤면 null 이다. */
    fun countedBeatAt(positionMs: Long): CountedBeat? =
        countedBeats.lastOrNull { it.startTick <= score.tickAt(positionMs) }.takeIf { positionMs < score.endMs }

    fun stepAt(positionMs: Long): EarTestStep? =
        steps.lastOrNull { it.startTick <= score.tickAt(positionMs) }?.step.takeIf { positionMs < score.endMs }

    /** [positionMs] 에 울리고 있는 칸. 앞의 예비 박이 끝난 자리부터 세고, 예비 박이 없으면 처음부터 센다. 예비 박이거나 다 울렸으면 null 이다. */
    fun cellAt(positionMs: Long): Int? {
        if (cellTick == null || positionMs >= score.endMs) return null
        val tick = score.tickAt(positionMs)
        val startBar = if (countInBars.isEmpty()) 0 else (countInBars.lastOrNull { it * score.ticksPerBar <= tick } ?: return null) + 1
        val sinceStart = tick - startBar * score.ticksPerBar
        return if (sinceStart < 0) null else sinceStart / cellTick
    }
}
