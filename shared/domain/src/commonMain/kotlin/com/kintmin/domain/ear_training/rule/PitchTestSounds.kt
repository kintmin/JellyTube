package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

fun PitchQuestion.soundOf(part: EarTestPart): EarTestSound = when (part) {
    EarTestPart.WHOLE -> earTestSoundOf(leadIn = { if (test.isRelative) playCadence(tonicMidi, tonality) }) { playAsked(midis) }

    EarTestPart.QUESTION -> earTestSoundOf { playAsked(midis) }

    EarTestPart.SOLUTION -> earTestSoundOf {
        when {
            test.isChord -> {
                midis.forEach { play(listOf(it), beats = 1) }
                play(midis, beats = 3)
            }

            test.isRelative -> {
                val walk = walkToTonic()
                walk.dropLast(1).forEach { play(listOf(it), beats = 1) }
                play(listOf(walk.last()), beats = 2)
            }

            else -> play(midis, beats = 3)
        }
    }
}

private fun EarTestLine.playAsked(midis: List<Int>) {
    mark(EarTestStep.Asked)
    play(midis, beats = 3)
}

/** 채점한 뒤 건반 하나가 내는 소리. */
fun PitchQuestion.soundOfKey(key: Int): MelodyScore = earTestSoundOf { play(listOf(midiOf(key)), beats = 2) }.score

/** 정답에서 음계를 밟아 가까운 으뜸음까지. 위아래가 갈리는 넷째 음과 다섯째 음 사이가 음계의 가운데다. */
internal fun PitchQuestion.walkToTonic(): List<Int> {
    val fromTonic = (midis.first() - tonicMidi).mod(SEMITONES_PER_OCTAVE)
    val scale = if (fromTonic in tonality.scale.pitchClasses) tonality.scale else tonality.leadingScale
    val degree = scale.degrees.indexOfFirst { it.semitones == fromTonic }
    val upperTonic = scale.degrees.size
    val steps = if (degree < upperTonic - degree) degree downTo 0 else degree..upperTonic
    return steps.map { midiOf(midis.first() - fromTonic, it, scale) }
}
