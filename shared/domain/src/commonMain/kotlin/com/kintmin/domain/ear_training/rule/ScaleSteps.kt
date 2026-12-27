package com.kintmin.domain.ear_training.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale

/** 으뜸화음의 음이 놓인 칸. 여기서 시작해야 으뜸음을 들려주지 않아도 조가 잡힌다. */
internal val TONIC_STEPS = listOf(0, 2, 4)

internal val Int.isTonicStep: Boolean get() = mod(Scale.IONIAN.degrees.size) in TONIC_STEPS

/** 으뜸음이 [tonicMidi] 인 일곱 음 음계 [scale] 에서 으뜸음부터 [step] 칸 떨어진 음. */
internal fun midiOf(tonicMidi: Int, step: Int, scale: Scale = Scale.IONIAN): Int =
    tonicMidi + step.floorDiv(scale.degrees.size) * SEMITONES_PER_OCTAVE + scale.degrees[step.mod(scale.degrees.size)].semitones
