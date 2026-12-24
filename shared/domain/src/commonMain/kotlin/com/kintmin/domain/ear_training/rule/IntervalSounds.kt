package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.IntervalQuestion
import com.kintmin.domain.ear_training.model.IntervalQuestion.Playing
import com.kintmin.domain.melody_studio.model.MelodyScore

/** [chosen] 이 틀렸으면 풀이 끝에 고른 답과 정답을 이어 들려준다. */
fun IntervalQuestion.soundOf(part: EarTestPart, chosen: EarInterval?): EarTestSound = when (part) {
    EarTestPart.WHOLE, EarTestPart.QUESTION -> earTestSoundOf { playInterval(answer, this@soundOf) }

    EarTestPart.SOLUTION -> earTestSoundOf {
        val notes = midisOf(answer)
        notes.forEach { play(listOf(it), beats = 1) }
        play(notes, beats = 2)
        rest()
        val doMidi = lowMidi - answer.lowFromDo
        playOverChord(chord = tonicChordOf(doMidi), melodies = notes)
        if (chosen != null && chosen != answer) {
            rest()
            playInterval(chosen, this@soundOf)
            rest()
            playInterval(answer, this@soundOf)
        }
    }
}

/** 채점한 뒤 보기 하나가 내는 소리. */
fun IntervalQuestion.soundOfInterval(interval: EarInterval): MelodyScore =
    earTestSoundOf { playInterval(interval, this@soundOfInterval) }.score

/** 문제의 낮은 음에서 [interval] 만큼 벌린 두 음. */
private fun IntervalQuestion.midisOf(interval: EarInterval): List<Int> = listOf(lowMidi, lowMidi + interval.semitones)

private fun EarTestLine.playInterval(interval: EarInterval, question: IntervalQuestion) {
    val notes = question.midisOf(interval)
    val (low, high) = notes
    val oneByOne = when (question.playing) {
        Playing.UP_AND_DOWN -> listOf(low, high, low)
        Playing.UP_THEN_TOGETHER -> listOf(low, high)
        Playing.DOWN_THEN_TOGETHER -> listOf(high, low)
        Playing.TOGETHER -> emptyList()
    }
    oneByOne.forEach { play(listOf(it), beats = 2) }
    if (question.playing != Playing.UP_AND_DOWN) play(notes, beats = 3)
}
