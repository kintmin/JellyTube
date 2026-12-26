package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.CadencePhrase
import com.kintmin.domain.ear_training.model.CadenceQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.melody_studio.model.MelodyScore

/** [chosen] 이 틀렸으면 풀이 끝에 고른 끝맺음과 정답을 같은 앞부분에 붙여 이어 들려준다. */
fun CadenceQuestion.soundOf(part: EarTestPart, chosen: Cadence?): EarTestSound = when (part) {
    EarTestPart.WHOLE -> earTestSoundOf(leadIn = { playTonic(tonicMidi, tonality) }) { playPhrase(phrases.getValue(answer)) }
    EarTestPart.QUESTION -> earTestSoundOf { playPhrase(phrases.getValue(answer)) }
    EarTestPart.SOLUTION -> earTestSoundOf {
        playBassThenChords(phrases.getValue(answer).endingVoicings)
        if (chosen != null && chosen != answer) {
            listOf(chosen, answer).forEach { cadence ->
                rest()
                playPhrase(phrases.getValue(cadence))
            }
        }
    }
}

/** 채점한 뒤 보기 하나가 내는 소리. */
fun CadenceQuestion.soundOfCadence(cadence: Cadence): MelodyScore =
    earTestSoundOf { playPhrase(phrases.getValue(cadence)) }.score

private fun EarTestLine.playPhrase(phrase: CadencePhrase) {
    playChords(phrase.voicings.dropLast(1))
    mark(EarTestStep.Chord(phrase.voicings.lastIndex))
    play(phrase.voicings.last(), beats = 4)
}
