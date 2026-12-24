package com.kintmin.domain.ear_training.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale

private val SCALE = Scale.IONIAN.degrees.map { it.semitones }

/** 으뜸화음의 음이 놓인 칸. 여기서 시작해야 도를 들려주지 않아도 조가 잡힌다. */
internal val TONIC_STEPS = listOf(0, 2, 4)

internal val Int.isTonicStep: Boolean get() = mod(SCALE.size) in TONIC_STEPS

/** 도가 [doMidi] 인 장음계에서 도부터 [step] 칸 떨어진 음. */
internal fun majorMidiOf(doMidi: Int, step: Int): Int =
    doMidi + step.floorDiv(SCALE.size) * SEMITONES_PER_OCTAVE + SCALE[step.mod(SCALE.size)]
