package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChordKindQuestion
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.musictheory.ChordKind
import kotlin.random.Random

/** 자리를 바꾸거나 옮기면 서로 같은 소리가 되는 종류를 한 난이도에 함께 두지 않는다. 정답이 둘이 된다. */
val EarTestLevel.chordKinds: List<ChordKind>
    get() = when (this) {
        EarTestLevel.BEGINNER -> listOf(ChordKind.MAJOR, ChordKind.MINOR)
        EarTestLevel.INTERMEDIATE ->
            listOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.DIMINISHED, ChordKind.AUGMENTED, ChordKind.SUS_4)

        EarTestLevel.ADVANCED ->
            listOf(ChordKind.MAJOR_7, ChordKind.DOMINANT_7, ChordKind.MINOR_7, ChordKind.HALF_DIMINISHED_7, ChordKind.DIMINISHED_7)
    }

fun nextChordKindQuestion(level: EarTestLevel, previous: ChordKindQuestion?, random: Random = Random) =
    nextChordKindQuestion(level.chordKinds, previous, random)

/** 앞 문제 [previous] 와 근음이 다른 다음 문제. 종류까지 다르게 하면 둘 중 하나를 고를 때 듣지 않고도 맞힌다. */
fun nextChordKindQuestion(choices: List<ChordKind>, previous: ChordKindQuestion?, random: Random = Random) = ChordKindQuestion(
    rootMidi = DO_RANGE.filter { it != previous?.rootMidi }.random(random),
    answer = choices.random(random),
)
