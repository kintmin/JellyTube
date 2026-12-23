package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchName
import kotlin.math.abs

/** Cm7 같은 화음 기호. 정해진 기호가 없는 화음은 null 이다. */
internal fun ChordKind.symbolFrom(root: PitchName): String? = when (this) {
    ChordKind.POLYCHORD -> "${(root + Interval.MAJOR_SECOND).symbol}/${root.symbol}"
    else -> symbolSuffix?.let { root.symbol + it }
}

internal val PitchName.symbol: String get() = letter.name + (if (accidental < 0) "♭" else "♯").repeat(abs(accidental))

private val ChordKind.symbolSuffix: String?
    get() = when (this) {
        ChordKind.MAJOR -> ""
        ChordKind.MINOR -> "m"
        ChordKind.DIMINISHED -> "dim"
        ChordKind.AUGMENTED -> "aug"
        ChordKind.ADD_9 -> "add9"
        ChordKind.MINOR_ADD_9 -> "m(add9)"
        ChordKind.ADD_11 -> "add11"
        ChordKind.MAJOR_6 -> "6"
        ChordKind.MINOR_6 -> "m6"
        ChordKind.SIX_NINE -> "6/9"
        ChordKind.MAJOR_7 -> "maj7"
        ChordKind.MINOR_7 -> "m7"
        ChordKind.DOMINANT_7 -> "7"
        ChordKind.MINOR_MAJOR_7 -> "m(maj7)"
        ChordKind.HALF_DIMINISHED_7 -> "m7(♭5)"
        ChordKind.DIMINISHED_7 -> "dim7"
        ChordKind.MAJOR_9 -> "maj9"
        ChordKind.MINOR_9 -> "m9"
        ChordKind.DOMINANT_9 -> "9"
        ChordKind.MINOR_MAJOR_9 -> "m(maj9)"
        ChordKind.DOMINANT_7_FLAT_9 -> "7(♭9)"
        ChordKind.DOMINANT_7_SHARP_9 -> "7(♯9)"
        ChordKind.MINOR_11 -> "m11"
        ChordKind.MAJOR_7_SHARP_11 -> "maj7(♯11)"
        ChordKind.DOMINANT_9_SHARP_11 -> "9(♯11)"
        ChordKind.DOMINANT_13 -> "13"
        ChordKind.DOMINANT_7_FLAT_13 -> "7(♭13)"
        ChordKind.SUS_4 -> "sus4"
        ChordKind.SUS_2 -> "sus2"
        ChordKind.DOMINANT_7_SUS_4 -> "7sus4"
        ChordKind.DOMINANT_9_SUS_4 -> "9sus4"
        ChordKind.POWER -> "5"
        else -> null
    }
