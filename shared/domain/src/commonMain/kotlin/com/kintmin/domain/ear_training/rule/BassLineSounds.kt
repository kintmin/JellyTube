package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

fun BassLineQuestion.soundOf(part: EarTestPart): EarTestSound = when (part) {
    EarTestPart.WHOLE -> earTestSoundOf(leadIn = { playCadence(doMidi) }) { playChords(chords) }
    EarTestPart.QUESTION -> earTestSoundOf { playChords(chords) }
    EarTestPart.SOLUTION -> earTestSoundOf {
        bass.forEach { play(listOf(it), beats = 2) }
        rest()
        playChords(chords)
    }
}

/** 채점한 뒤 건반 하나가 내는 소리. */
fun BassLineQuestion.soundOfKey(key: Int): MelodyScore = earTestSoundOf { play(listOf(midiOf(key)), beats = 2) }.score

/** 건반의 양 끝인 도와 시는 문제에서 울린 음에 가까운 옥타브로 낸다. 그대로 두면 이웃한 두 음이 한 옥타브 가까이 벌어진다. */
private fun BassLineQuestion.midiOf(key: Int): Int {
    val midi = doMidi - SEMITONES_PER_OCTAVE + key
    val ways = when (key) {
        0 -> listOf(midi, midi + SEMITONES_PER_OCTAVE)
        SEMITONES_PER_OCTAVE - 1 -> listOf(midi, midi - SEMITONES_PER_OCTAVE)
        else -> listOf(midi)
    }
    return ways.minBy { way -> bass.minOf { abs(it - way) } }
}

private fun EarTestLine.playChords(chords: List<List<Int>>) = chords.forEach { play(it, beats = 2) }
