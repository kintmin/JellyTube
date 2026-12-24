package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.melody_studio.model.MelodyScore

fun BassLineQuestion.soundOf(part: EarTestPart): EarTestSound = when (part) {
    EarTestPart.WHOLE -> earTestSoundOf(leadIn = { playCadence(tonicMidi, tonality) }) { playChords(chords) }
    EarTestPart.QUESTION -> earTestSoundOf { playChords(chords) }
    EarTestPart.SOLUTION -> earTestSoundOf { playBassThenChords(chords) }
}

/** 채점한 뒤 건반 하나가 내는 소리. */
fun BassLineQuestion.soundOfKey(key: Int): MelodyScore =
    earTestSoundOf { play(listOf(bassMidiNear(bass, tonicMidi, tonality.fromTonic(key))), beats = 2) }.score
