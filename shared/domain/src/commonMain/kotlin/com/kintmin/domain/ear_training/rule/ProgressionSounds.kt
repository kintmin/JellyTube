package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionQuestion
import com.kintmin.domain.melody_studio.model.MelodyScore

fun ProgressionQuestion.soundOf(part: EarTestPart): EarTestSound = when (part) {
    EarTestPart.WHOLE -> earTestSoundOf(leadIn = { playCadence(tonicMidi, tonality) }) { playChords(voicings) }
    EarTestPart.QUESTION -> earTestSoundOf { playChords(voicings) }
    EarTestPart.SOLUTION -> earTestSoundOf { playBassThenChords(voicings) }
}

/** 고른 진행 [chosen] 다음에 정답을 들려준다. */
fun ProgressionQuestion.soundOfComparison(chosen: List<ProgressionChord>): EarTestSound = earTestSoundOf {
    playChords(voicingsOf(tonicMidi, chosen.map { it.tones }))
    rest()
    playChords(voicings)
}

/** 채점한 뒤 보기 하나가 내는 소리. 정답인 화음은 문제에서 울린 그대로 낸다. */
fun ProgressionQuestion.soundOfChord(chord: ProgressionChord): MelodyScore {
    val midis = voicings.getOrNull(answer.indexOf(chord)) ?: run {
        val upper = voicingsOf(tonicMidi, (answer + chord).map { it.tones }).last().drop(1)
        listOf(bassMidiNear(voicings.map { it.first() }, tonicMidi, chord.bass)) + upper
    }
    return earTestSoundOf { play(midis, beats = 2) }.score
}
