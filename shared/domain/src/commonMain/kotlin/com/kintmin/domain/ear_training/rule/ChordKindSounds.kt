package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChordKindQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.ChordKind

/** [chosen] 이 틀렸으면 풀이 끝에 고른 답과 정답을 이어 들려준다. */
fun ChordKindQuestion.soundOf(part: EarTestPart, chosen: ChordKind?): EarTestSound = when (part) {
    EarTestPart.WHOLE, EarTestPart.QUESTION -> earTestSoundOf { play(midisOf(answer), beats = 3) }

    EarTestPart.SOLUTION -> earTestSoundOf {
        midisOf(answer).forEach { play(listOf(it), beats = 1) }
        play(midisOf(answer), beats = 3)
        if (chosen != null && chosen != answer) {
            rest()
            play(midisOf(chosen), beats = 3)
            play(midisOf(answer), beats = 3)
        }
    }
}

/** 채점한 뒤 보기 하나가 내는 소리. */
fun ChordKindQuestion.soundOfKind(kind: ChordKind): MelodyScore = earTestSoundOf { play(midisOf(kind), beats = 3) }.score
