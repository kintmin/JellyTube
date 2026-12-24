package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 저음은 박에, 화음은 박과 박 사이에 친다. */
internal fun VoicedProgression.syncopation() = eachChord { chord ->
    repeat(beatsPerBar) { beat ->
        play(beat * BEAT, EIGHTH, chord.bass, SOFT)
        play(beat * BEAT + EIGHTH, EIGHTH, chord.upper, ACCENT)
    }
}

/** 한 박을 둘로 나누되 앞을 뒤의 두 배로 늘인다. */
internal fun VoicedProgression.swing() = eachChord { chord ->
    val tones = chord.tones(6)
    val count = bar / EIGHTH
    repeat(count) { index ->
        val beat = index / 2 * BEAT
        val key = tones[1 + minOf(index, count - index)]
        if (index % 2 == 0) play(beat, 2 * TRIPLET, key, ACCENT) else play(beat + 2 * TRIPLET, TRIPLET, key, NORMAL)
    }
    repeat(beatsPerBar) { play(it * BEAT, BEAT, chord.lowBass, SOFT) }
}

internal fun VoicedProgression.tresillo() = eachChord(length = 4 * BEAT) { chord ->
    repeat(8) { play(it * EIGHTH, EIGHTH * 5 / 8, chord.lowBass, FAINT) }
    play(0, 3 * EIGHTH, chord.upper.thinTo(6), ACCENT)
    play(3 * EIGHTH, 3 * EIGHTH, chord.upper.thinTo(6), ACCENT)
    play(6 * EIGHTH, 2 * EIGHTH, chord.upper.thinTo(6), ACCENT)
}

internal fun VoicedProgression.compoundMeter() = eachChord { chord ->
    repeat(bar / TRIPLET) { play(it * TRIPLET, TRIPLET, chord.upper.thinTo(5), if (it % 3 == 0) STRONG else SOFT) }
    for (strong in 0 until bar step strongEvery) {
        val held = strongEvery - TRIPLET
        play(strong, held, chord.lowBass, ACCENT)
        play(strong + held, TRIPLET, chord.lowFifth, ACCENT)
    }
}

/** 저음은 세 박씩 두 번, 화음은 두 박씩 세 번이다. */
internal fun VoicedProgression.hemiola() = eachChord(length = 6 * BEAT) { chord ->
    for (bar in listOf(0, 3 * BEAT)) {
        play(bar, BEAT, chord.lowBass, ACCENT)
        play(bar + BEAT, EIGHTH, chord.lowBass + SEMITONES_PER_OCTAVE, FAINT)
        play(bar + 2 * BEAT, EIGHTH, chord.lowBass + SEMITONES_PER_OCTAVE, FAINT)
    }
    repeat(3) { play(it * 2 * BEAT, 2 * BEAT, chord.upper.thinTo(6), ACCENT) }
}

internal fun VoicedProgression.threeAgainstTwo() = eachChord { chord ->
    val tones = chord.tones(4)
    val third = strongEvery / 3
    val half = strongEvery / 2
    for (strong in 0 until bar step strongEvery) {
        repeat(3) { play(strong + it * third, third, tones[it + 1], ACCENT) }
        repeat(2) { play(strong + it * half, half, chord.lowBass, STRONG) }
    }
}

/** 화음이 바뀌어도 위의 세 칸짜리 모양과 아래의 네 칸짜리 모양은 이어진다. */
internal fun VoicedProgression.polymeter() = eachChordIndexed { index, chord ->
    val upper = chord.tones(5).let { listOf(it[4], it[2], it[3]) }
    val lower = listOf(chord.lowBass, chord.lowBass + SEMITONES_PER_OCTAVE, chord.lowFifth, chord.lowBass + SEMITONES_PER_OCTAVE)
    val count = bar / EIGHTH
    repeat(count) {
        val step = index * count + it
        play(it * EIGHTH, EIGHTH, upper[step % 3], if (step % 3 == 0) ACCENT else SOFT)
        play(it * EIGHTH, EIGHTH, lower[step % 4], if (step % 4 == 0) STRONG else FAINT)
    }
}

internal fun VoicedProgression.sevenEight() = eachChord(length = 7 * BEAT) { chord ->
    for (bar in listOf(0, 7 * EIGHTH)) {
        repeat(7) {
            val start = bar + it * EIGHTH
            if (it in listOf(0, 2, 4)) play(start, EIGHTH, chord.full, ACCENT) else play(start, EIGHTH, chord.top, SOFT)
        }
    }
}

/** 다섯 칸짜리 리듬을 네 칸짜리 박 위에 이어 쳐서 밀리게 한다. 화음이 바뀌어도 리듬은 이어진다. */
internal fun VoicedProgression.displacement() = eachChordIndexed { index, chord ->
    repeat(beatsPerBar) { play(it * BEAT, BEAT, chord.lowBass, NORMAL) }
    val count = bar / EIGHTH
    repeat(count) {
        val position = (index * count + it) % 5
        if (position < 3) play(it * EIGHTH, EIGHTH * 5 / 8, chord.upper.thinTo(6), if (position == 0) ACCENT else NORMAL)
    }
}

/** 두 박과 나머지 박을 저마다 긴 음과 짧은 음으로 나눈다. 짧은 음은 다음에 올 맨 위 음의 바로 아래 음이다. */
internal fun VoicedProgression.frenchOverture() = eachChordIndexed { index, chord ->
    val nextTops = listOf(chord.top, (chords.getOrNull(index + 1) ?: chord).top)
    listOf(0, 2 * BEAT, bar).zipWithNext().zip(nextTops) { (start, end), nextTop ->
        val short = end - SIXTEENTH
        play(start, short - start, listOf(chord.lowBass) + chord.upper, if (start == 0) ACCENT else STRONG)
        play(short, SIXTEENTH, stepFrom(nextTop, isAbove = false), NORMAL)
    }
}
