package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Scale

fun PitchQuestion.soundOf(part: EarTestPart): EarTestSound = when (part) {
    EarTestPart.WHOLE -> earTestSoundOf(leadIn = { if (test.isRelative) playCadence(doMidi) }) { play(midis, beats = 3) }

    EarTestPart.QUESTION -> earTestSoundOf { play(midis, beats = 3) }

    EarTestPart.SOLUTION -> earTestSoundOf {
        when {
            test.isChord -> {
                midis.forEach { play(listOf(it), beats = 1) }
                play(midis, beats = 3)
            }

            test.isRelative -> {
                val walk = walkToDo()
                walk.dropLast(1).forEach { play(listOf(it), beats = 1) }
                play(listOf(walk.last()), beats = 2)
            }

            else -> play(midis, beats = 3)
        }
    }
}

/** 채점한 뒤 건반 하나가 내는 소리. */
fun PitchQuestion.soundOfKey(key: Int): MelodyScore = earTestSoundOf { play(listOf(midiOf(key)), beats = 2) }.score

/** 정답에서 음계를 밟아 가까운 도까지. 위아래가 갈리는 파와 솔 사이가 음계의 가운데다. */
private fun PitchQuestion.walkToDo(): List<Int> {
    val degree = (0 until Scale.IONIAN.degrees.size).first { majorDegree(it) == midis.first() - doMidi }
    val upperDo = Scale.IONIAN.degrees.size
    val steps = if (degree < upperDo - degree) degree downTo 0 else degree..upperDo
    return steps.map { doMidi + majorDegree(it) }
}
