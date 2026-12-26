package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.Polyrhythm
import com.kintmin.domain.ear_training.model.PolyrhythmQuestion
import com.kintmin.domain.ear_training.model.PolyrhythmQuestion.MeetingCue
import kotlin.random.Random

/** 좁으면 한쪽이 얼마나 촘촘한지만 듣고 맞힌다. */
private val POLYRHYTHM_BPM_RANGE = 48..92

/** 고급은 만나는 자리를 알려 주지 않아, 4 대 2 처럼 한 바퀴에 두 번 만나는 것은 2 대 1 로도 들린다. */
val EarTestLevel.polyrhythms: List<Polyrhythm>
    get() = when (this) {
        EarTestLevel.BEGINNER -> listOf(Polyrhythm.FOUR_TWO, Polyrhythm.THREE_TWO, Polyrhythm.TWO_THREE)
        EarTestLevel.INTERMEDIATE ->
            listOf(Polyrhythm.THREE_TWO, Polyrhythm.TWO_THREE, Polyrhythm.FOUR_THREE, Polyrhythm.THREE_FOUR)

        EarTestLevel.ADVANCED -> EarTestLevel.INTERMEDIATE.polyrhythms + listOf(Polyrhythm.FIVE_THREE, Polyrhythm.FIVE_FOUR)
    }

/** 앞 문제 [previous] 와 빠르기가 다른 다음 문제. */
fun nextPolyrhythmQuestion(level: EarTestLevel, previous: PolyrhythmQuestion?, random: Random = Random) = PolyrhythmQuestion(
    answer = level.polyrhythms.random(random),
    bpm = POLYRHYTHM_BPM_RANGE.filter { it != previous?.bpm }.random(random),
    tonicMidi = DO_RANGE.random(random),
    meetingCue = when (level) {
        EarTestLevel.BEGINNER -> MeetingCue.HIGHER_AND_STRONGER
        EarTestLevel.INTERMEDIATE -> MeetingCue.STRONGER
        EarTestLevel.ADVANCED -> MeetingCue.NONE
    },
)
