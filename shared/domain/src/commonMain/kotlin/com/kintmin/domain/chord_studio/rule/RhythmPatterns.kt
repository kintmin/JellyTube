package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 베이스는 박에, 화음은 박과 박 사이에 친다. */
internal fun VoicedProgression.offBeat() = eachChord { chord ->
    beats.forEach { (start, length) ->
        playBass(start, EIGHTH, chord.bass, STRONG)
        for (offBeat in EIGHTH until length step EIGHTH) play(start + offBeat, EIGHTH, chord.upper, ACCENT)
    }
}

/** 다음 화음을 반 박 먼저 쳐서 마디 너머로 끈다. 베이스가 박을 지켜야 당겨진 것이 들린다. */
internal fun VoicedProgression.anticipation(): Phrase {
    val held = 3 * EIGHTH
    val push = bar - EIGHTH
    val phrase = eachChordIndexed { index, chord ->
        strongBeats.forEach { (start, length) -> playBass(start, length, chord.bass, STRONG) }
        val next = nextOf(index)
        val strikes = (0 until push step held).filter { push - it > EIGHTH }
        strikes.forEach { start ->
            val end = minOf(start + held, push).takeIf { start != strikes.last() } ?: if (next == null) bar else push
            // 앞 화음의 끝에서 미리 친 것이 아직 울린다.
            if (start > 0 || index == 0) play(start, end - start, chord.upper, if (start == 0) STRONG else NORMAL)
        }
        if (next != null) play(push, EIGHTH + held, next.upper, ACCENT)
    }
    return Phrase(phrase.bass, phrase.upper, phrase.chords, phrase.endTick, lead = EIGHTH)
}

/** 한 박을 둘로 나누되 앞을 뒤의 두 배로 늘인다. */
internal fun VoicedProgression.swing() = eachChord { chord ->
    val count = 2 * beats.size
    val tones = chord.tones((beats.size + 1).coerceAtLeast(5))
    fun keyAt(index: Int) = tones[minOf(index, count - index)]
    beats.forEachIndexed { index, (start, length) ->
        play(start, 2 * TRIPLET, keyAt(2 * index), ACCENT)
        play(start + 2 * TRIPLET, length - 2 * TRIPLET, keyAt(2 * index + 1), NORMAL)
        playBass(start, length, chord.bass, NORMAL)
    }
}

/** 마디마다 첫 박에 짧게, 둘째 박의 흔들린 뒤쪽에 길게 친다. */
internal fun VoicedProgression.charleston() = eachChord { chord ->
    val oneBar = MelodyScore.ticksPerBarOf(beatsPerBar)
    val second = BEAT + 2 * TRIPLET
    strongBeats.forEach { (start, length) -> playBass(start, length, chord.bass, NORMAL) }
    for (start in 0 until bar step oneBar) {
        play(start, BEAT * 5 / 8, chord.upper, STRONG)
        play(start + second, oneBar - second, chord.upper, ACCENT)
    }
}

internal fun VoicedProgression.tresillo() = eachChord(length = 4 * BEAT) { chord ->
    repeat(8) { playBass(it * EIGHTH, EIGHTH * 5 / 8, chord.bass, SOFT) }
    play(0, 3 * EIGHTH, chord.upper, ACCENT)
    play(3 * EIGHTH, 3 * EIGHTH, chord.upper, ACCENT)
    play(6 * EIGHTH, 2 * EIGHTH, chord.upper, ACCENT)
}

internal fun VoicedProgression.compoundMeter() = eachChord { chord ->
    beats.forEach { (start, length) ->
        repeat(3) { play(start + it * length / 3, length / 3, chord.upper, if (it == 0) STRONG else SOFT) }
    }
    for ((start, length) in strongBeats) {
        val held = length - TRIPLET
        playBass(start, held, chord.lowBass, ACCENT)
        playBass(start + held, TRIPLET, chord.lowFifth, ACCENT)
    }
}

/** 베이스는 세 박씩 두 번, 화음은 두 박씩 세 번이다. */
internal fun VoicedProgression.hemiola() = eachChord(length = 6 * BEAT) { chord ->
    for (bar in listOf(0, 3 * BEAT)) {
        playBass(bar, BEAT, chord.lowBass, ACCENT)
        playBass(bar + BEAT, EIGHTH, chord.lowBass + SEMITONES_PER_OCTAVE, FAINT)
        playBass(bar + 2 * BEAT, EIGHTH, chord.lowBass + SEMITONES_PER_OCTAVE, FAINT)
    }
    repeat(3) { play(it * 2 * BEAT, 2 * BEAT, chord.upper, ACCENT) }
}

internal fun VoicedProgression.threeAgainstTwo() = eachChord { chord ->
    val tones = chord.tones(3)
    for ((start, length) in strongBeats) {
        repeat(3) { play(start + it * length / 3, length / 3, tones[it], ACCENT) }
        repeat(2) { playBass(start + it * length / 2, length / 2, chord.bass, STRONG) }
    }
}

internal fun VoicedProgression.fourAgainstThree() = eachChord { chord ->
    val tones = chord.tones(4)
    for ((start, length) in strongBeats) {
        repeat(4) { play(start + it * length / 4, length / 4, tones[it], if (it == 0) ACCENT else NORMAL) }
        repeat(3) { playBass(start + it * length / 3, length / 3, chord.bass, STRONG) }
    }
}

/** 화음이 바뀌어도 위의 세 칸짜리 모양과 아래의 네 칸짜리 모양은 이어진다. */
internal fun VoicedProgression.polymeter() = eachChordIndexed { index, chord ->
    val upper = chord.tones(3).let { (low, middle, high) -> listOf(high, low, middle) }
    val lower = listOf(chord.lowBass, chord.lowBass + SEMITONES_PER_OCTAVE, chord.lowFifth, chord.lowBass + SEMITONES_PER_OCTAVE)
    val count = bar / EIGHTH
    repeat(count) {
        val step = index * count + it
        play(it * EIGHTH, EIGHTH, upper[step % 3], if (step % 3 == 0) ACCENT else SOFT)
        playBass(it * EIGHTH, EIGHTH, lower[step % 4], if (step % 4 == 0) STRONG else FAINT)
    }
}

/** 왈츠의 세 박 뒤에 두 박을 더 걷는다. */
internal fun VoicedProgression.fiveFour() = eachChord(length = 5 * BEAT) { chord ->
    playBass(0, BEAT, chord.lowBass, ACCENT)
    playBass(3 * BEAT, BEAT, chord.lowFifth, STRONG)
    listOf(1, 2, 4).forEach { play(it * BEAT, BEAT * 5 / 8, chord.upper, SOFT) }
}

internal fun VoicedProgression.sevenEight() = eachChord(length = 7 * BEAT) { chord ->
    for (bar in listOf(0, 7 * EIGHTH)) {
        repeat(7) {
            val start = bar + it * EIGHTH
            if (it in listOf(0, 2, 4)) play(start, EIGHTH, chord, ACCENT) else play(start, EIGHTH, chord.top, SOFT)
        }
    }
}

/** 다섯 칸짜리 리듬을 네 칸짜리 박 위에 이어 쳐서 밀리게 한다. 화음이 바뀌어도 리듬은 이어진다. */
internal fun VoicedProgression.displacement() = eachChordIndexed { index, chord ->
    beats.forEach { (start, length) -> playBass(start, length, chord.bass, NORMAL) }
    val count = bar / EIGHTH
    repeat(count) {
        val position = (index * count + it) % 5
        if (position < 3) play(it * EIGHTH, EIGHTH * 5 / 8, chord.upper, if (position == 0) ACCENT else NORMAL)
    }
}

/** 센박마다 긴 음과 짧은 음으로 나눈다. 짧은 음은 다음에 올 맨 윗소리의 바로 아래 음이다. */
internal fun VoicedProgression.frenchOverture() = eachChordIndexed { index, chord ->
    strikes.forEach { strike ->
        val next = if (strike == strikes.last()) nextOf(index) ?: chord else chord
        play(strike.start, strike.length - SIXTEENTH, chord, if (strike.start == 0) ACCENT else STRONG)
        play(strike.start + strike.length - SIXTEENTH, SIXTEENTH, stepFrom(next.top, isAbove = false), NORMAL)
    }
}
