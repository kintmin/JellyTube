package com.kintmin.presentation.component.piano

import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter

private const val BLACK_KEY_WIDTH_RATIO = 0.6f

private val WHITE_KEY_CLASSES = PitchLetter.entries.map { it.semitones }.toSet()
internal val Int.isWhiteKey: Boolean get() = mod(Pitch.SEMITONES_PER_OCTAVE) in WHITE_KEY_CLASSES

/** 건반 번호 [range] 를 [width] 에 늘어놓은 자리. */
internal class PianoKeyLayout(range: IntRange, width: Float) {

    val whites = range.filter { it.isWhiteKey }
    val blacks = range.filterNot { it.isWhiteKey }
    val whiteWidth = width / whites.size
    val blackWidth = whiteWidth * BLACK_KEY_WIDTH_RATIO

    fun centerOf(midi: Int): Float {
        val whitesBelow = whites.count { it < midi }
        return (if (midi.isWhiteKey) whitesBelow + 0.5f else whitesBelow.toFloat()) * whiteWidth
    }
}
