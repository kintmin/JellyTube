package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import kotlin.math.sign

internal val Pitch.label: String get() = name.label

/** 겹올림표와 겹내림표는 낯설어 같은 건반의 이웃 이름으로 적는다. */
internal val PitchName.label: String
    get() = when (accidental) {
        0 -> letter.label
        1 -> "${letter.label}♯"
        -1 -> "${letter.label}♭"
        else -> (this + Interval(steps = accidental.sign, semitones = 0)).label
    }

private val PitchLetter.label: String
    get() = when (this) {
        PitchLetter.C -> "도"
        PitchLetter.D -> "레"
        PitchLetter.E -> "미"
        PitchLetter.F -> "파"
        PitchLetter.G -> "솔"
        PitchLetter.A -> "라"
        PitchLetter.B -> "시"
    }
