package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.IntervalQuestion
import com.kintmin.domain.ear_training.model.IntervalQuestion.Playing
import com.kintmin.domain.ear_training.model.Tonality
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
        playOverChord(chord = tonicChordOf(doMidi, Tonality.MAJOR), melodies = notes)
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

/** 문제에서 먼저 울린 음을 그대로 두고 [interval] 만큼 벌린 두 음을 낮은 음부터 담는다. 첫 음이 다르면 견줘 들을 수 없다. */
private fun IntervalQuestion.midisOf(interval: EarInterval): List<Int> {
    val low = if (playing == Playing.DOWN_THEN_TOGETHER) lowMidi + answer.semitones - interval.semitones else lowMidi
    return listOf(low, low + interval.semitones)
}

private fun EarTestLine.playInterval(interval: EarInterval, question: IntervalQuestion) {
    val notes = question.midisOf(interval)
    val (low, high) = notes
    val oneByOne = when (question.playing) {
        Playing.UP_AND_DOWN -> listOf(low, high, low)
        Playing.UP_THEN_TOGETHER -> listOf(low, high)
        Playing.DOWN_THEN_TOGETHER -> listOf(high, low)
        Playing.TOGETHER -> emptyList()
    }
    oneByOne.forEachIndexed { index, note ->
        mark(EarTestStep.Note(index))
        play(listOf(note), beats = 2)
    }
    if (question.playing != Playing.UP_AND_DOWN) {
        mark(EarTestStep.Note(oneByOne.size))
        play(notes, beats = 3)
    }
}
