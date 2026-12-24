package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

fun BassLineQuestion.soundOf(part: EarTestPart): EarTestSound = when (part) {
    EarTestPart.WHOLE -> earTestSoundOf(leadIn = { playCadence(doMidi) }) { playChords(chords) }
    EarTestPart.QUESTION -> earTestSoundOf { playChords(chords) }
    EarTestPart.SOLUTION -> earTestSoundOf {
        bass.forEach { play(listOf(it), beats = 2) }
        rest()
        playChords(chords)
    }
}

/** 채점한 뒤 건반 하나가 내는 소리. 베이스가 울린 옥타브로 낸다. */
fun BassLineQuestion.soundOfKey(key: Int): MelodyScore =
    earTestSoundOf { play(listOf(doMidi - SEMITONES_PER_OCTAVE + key), beats = 2) }.score

private fun EarTestLine.playChords(chords: List<List<Int>>) = chords.forEach { play(it, beats = 2) }
