package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 춤곡은 화음마다 세 박짜리 두 마디를 친다. */
private val BARS = listOf(0, 3 * BEAT)

internal fun VoicedProgression.waltz() = eachChord(length = 6 * BEAT) { chord ->
    for (bar in BARS) {
        play(bar, BEAT, chord.lowBass, ACCENT)
        listOf(1, 2).forEach { play(bar + it * BEAT, BEAT * 5 / 8, chord.upper, SOFT) }
    }
}

/** 첫 마디는 둘째 박, 둘째 마디는 셋째 박이 세다. */
internal fun VoicedProgression.mazurka() = eachChord(length = 6 * BEAT) { chord ->
    val ladder = chord.melodyLadder
    BARS.forEachIndexed { index, bar ->
        play(bar, BEAT, chord.lowBass, SOFT)
        play(bar, 3 * SIXTEENTH, ladder[1], NORMAL)
        play(bar + 3 * SIXTEENTH, SIXTEENTH, ladder[0], SOFT)
        listOf(1, 2).forEach { beat ->
            val isAccented = beat == index + 1
            val keys = chord.upper.thinTo(5) + if (isAccented) ladder[2] else ladder[1]
            play(bar + beat * BEAT, if (isAccented) BEAT else BEAT * 5 / 8, keys, if (isAccented) ACCENT else SOFT)
        }
    }
}

internal fun VoicedProgression.minuet() = eachChord(length = 6 * BEAT) { chord ->
    val ladder = chord.melodyLadder
    val left = chord.tones(3)
    BARS.zip(listOf(listOf(2, 0, 1, 2), listOf(3, 2, 1, 0))) { bar, melody ->
        repeat(3) { play(bar + it * BEAT, BEAT * 5 / 8, left[it], FAINT) }
        play(bar, BEAT, ladder[melody[0]], STRONG)
        play(bar + BEAT, EIGHTH, ladder[melody[1]], NORMAL)
        play(bar + BEAT + EIGHTH, EIGHTH, ladder[melody[2]], NORMAL)
        play(bar + 2 * BEAT, BEAT, ladder[melody[3]], NORMAL)
    }
}

/** 첫 박만 8분음표 하나와 16분음표 둘이고 나머지는 8분음표다. */
internal fun VoicedProgression.polonaise() = eachChord(length = 6 * BEAT) { chord ->
    val keys = listOf(chord.lowBass) + chord.upper
    for (bar in BARS) {
        play(bar, EIGHTH, keys, ACCENT)
        listOf(EIGHTH, EIGHTH + SIXTEENTH).forEach { play(bar + it, SIXTEENTH, keys, SOFT) }
        (2..5).forEach { play(bar + it * EIGHTH, EIGHTH, keys, if (it % 2 == 0) STRONG else SOFT) }
    }
}

internal fun VoicedProgression.habanera() = eachChord(length = 4 * BEAT) { chord ->
    for (bar in listOf(0, 2 * BEAT)) {
        play(bar, 3 * SIXTEENTH, chord.lowBass, ACCENT)
        play(bar + 3 * SIXTEENTH, SIXTEENTH, chord.lowFifth, NORMAL)
        play(bar + BEAT, EIGHTH, chord.lowBass + SEMITONES_PER_OCTAVE, STRONG)
        play(bar + BEAT + EIGHTH, EIGHTH, chord.lowFifth, NORMAL)
        listOf(0, BEAT).forEach { play(bar + it, EIGHTH, chord.upper.thinTo(6), SOFT) }
    }
}
