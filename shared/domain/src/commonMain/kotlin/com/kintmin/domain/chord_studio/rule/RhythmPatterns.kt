package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 저음은 박에, 화음은 박과 박 사이에 친다. */
internal fun VoicedProgression.syncopation() = eachChord(beats = 4) { chord ->
    repeat(4) { beat ->
        play(beat * BEAT, EIGHTH, chord.bass, SOFT)
        play(beat * BEAT + EIGHTH, EIGHTH, chord.upper, ACCENT)
    }
}

/** 한 박을 둘로 나누되 앞을 뒤의 두 배로 늘인다. */
internal fun VoicedProgression.swing() = eachChord(beats = 4) { chord ->
    val tones = chord.tones(6)
    listOf(1, 2, 3, 4, 5, 4, 3, 2).forEachIndexed { index, tone ->
        val beat = index / 2 * BEAT
        if (index % 2 == 0) play(beat, 2 * TRIPLET, tones[tone], ACCENT) else play(beat + 2 * TRIPLET, TRIPLET, tones[tone], NORMAL)
    }
    repeat(4) { play(it * BEAT, BEAT, chord.lowBass, SOFT) }
}

internal fun VoicedProgression.tresillo() = eachChord(beats = 4) { chord ->
    repeat(8) { play(it * EIGHTH, EIGHTH * 5 / 8, chord.lowBass, FAINT) }
    play(0, 3 * EIGHTH, chord.upper.thinTo(6), ACCENT)
    play(3 * EIGHTH, 3 * EIGHTH, chord.upper.thinTo(6), ACCENT)
    play(6 * EIGHTH, 2 * EIGHTH, chord.upper.thinTo(6), ACCENT)
}

internal fun VoicedProgression.compoundMeter() = eachChord(beats = 4) { chord ->
    repeat(12) { play(it * TRIPLET, TRIPLET, chord.upper.thinTo(5), if (it % 3 == 0) STRONG else SOFT) }
    for (half in listOf(0, 2 * BEAT)) {
        play(half, 5 * TRIPLET, chord.lowBass, ACCENT)
        play(half + 5 * TRIPLET, TRIPLET, chord.lowFifth, ACCENT)
    }
}

/** 저음은 세 박씩 두 번, 화음은 두 박씩 세 번이다. */
internal fun VoicedProgression.hemiola() = eachChord(beats = 6) { chord ->
    for (bar in listOf(0, 3 * BEAT)) {
        play(bar, BEAT, chord.lowBass, ACCENT)
        play(bar + BEAT, EIGHTH, chord.lowBass + SEMITONES_PER_OCTAVE, FAINT)
        play(bar + 2 * BEAT, EIGHTH, chord.lowBass + SEMITONES_PER_OCTAVE, FAINT)
    }
    repeat(3) { play(it * 2 * BEAT, 2 * BEAT, chord.upper.thinTo(6), ACCENT) }
}

internal fun VoicedProgression.threeAgainstTwo() = eachChord(beats = 4) { chord ->
    val tones = chord.tones(4)
    for (half in listOf(0, 2 * BEAT)) {
        repeat(3) { play(half + it * 2 * TRIPLET, 2 * TRIPLET, tones[it + 1], ACCENT) }
        repeat(2) { play(half + it * BEAT, BEAT, chord.lowBass, STRONG) }
    }
}

/** 화음이 바뀌어도 위의 세 칸짜리 모양은 이어진다. */
internal fun VoicedProgression.polymeter() = eachChordIndexed(beats = 4) { index, chord ->
    val upper = chord.tones(5).let { listOf(it[4], it[2], it[3]) }
    val lower = listOf(chord.lowBass, chord.lowBass + SEMITONES_PER_OCTAVE, chord.lowFifth, chord.lowBass + SEMITONES_PER_OCTAVE)
    repeat(8) {
        val position = (index * 8 + it) % 3
        play(it * EIGHTH, EIGHTH, upper[position], if (position == 0) ACCENT else SOFT)
        play(it * EIGHTH, EIGHTH, lower[it % 4], if (it % 4 == 0) STRONG else FAINT)
    }
}

internal fun VoicedProgression.sevenEight() = eachChord(beats = 7) { chord ->
    for (bar in listOf(0, 7 * EIGHTH)) {
        repeat(7) {
            val start = bar + it * EIGHTH
            if (it in listOf(0, 2, 4)) play(start, EIGHTH, chord.full, ACCENT) else play(start, EIGHTH, chord.top, SOFT)
        }
    }
}

/** 다섯 칸짜리 리듬을 네 칸짜리 박 위에 이어 쳐서 밀리게 한다. 화음이 바뀌어도 리듬은 이어진다. */
internal fun VoicedProgression.displacement() = eachChordIndexed(beats = 4) { index, chord ->
    repeat(4) { play(it * BEAT, BEAT, chord.lowBass, NORMAL) }
    repeat(8) {
        val position = (index * 8 + it) % 5
        if (position < 3) play(it * EIGHTH, EIGHTH * 5 / 8, chord.upper.thinTo(6), if (position == 0) ACCENT else NORMAL)
    }
}

/** 두 박을 7 대 1 로 나눈다. 짧은 음은 다음에 올 맨 위 음의 바로 아래 음이다. */
internal fun VoicedProgression.frenchOverture() = eachChordIndexed(beats = 4) { index, chord ->
    val nextTops = listOf(chord.top, (chords.getOrNull(index + 1) ?: chord).top)
    nextTops.forEachIndexed { half, nextTop ->
        val start = half * 2 * BEAT
        play(start, 7 * SIXTEENTH, listOf(chord.lowBass) + chord.upper, if (half == 0) ACCENT else STRONG)
        play(start + 7 * SIXTEENTH, SIXTEENTH, stepFrom(nextTop, isAbove = false), NORMAL)
    }
}
