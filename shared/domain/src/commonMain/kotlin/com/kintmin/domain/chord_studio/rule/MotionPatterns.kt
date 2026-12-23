package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 화음마다 제 길이만큼 울리고, 그 길이가 한 번에 누르는 것보다 길면 다시 친다. */
internal fun VoicedProgression.block() = eachChordIndexed({ it.length }) { _, chord ->
    for (start in 0 until chord.length step holdTick) {
        play(start, minOf(holdTick, chord.length - start), chord.keys, if (start == 0) STRONG else NORMAL)
    }
}

internal fun VoicedProgression.upward() = eachChord(beats = 4) { sweep(it.tones(8)) }

internal fun VoicedProgression.downward() = eachChord(beats = 4) { sweep(it.tones(8).asReversed()) }

private fun NoteWriter.sweep(keys: List<Int>) = repeat(16) {
    play(it * SIXTEENTH, SIXTEENTH, keys[it % keys.size], if (it % keys.size == 0) ACCENT else SOFT)
}

/** 음이 많은 화음도 빠뜨리지 않고 모두 지난다. */
internal fun VoicedProgression.upAndDown() = eachChord(beats = 4) { chord ->
    val tones = chord.tones(chord.full.size.coerceAtLeast(5))
    val wave = tones + tones.subList(1, tones.lastIndex).asReversed()
    val step = if (wave.size > 8) SIXTEENTH else EIGHTH
    repeat(4 * BEAT / step) { play(it * step, step, wave[it % wave.size], if (it * step % (2 * BEAT) == 0) ACCENT else SOFT) }
}

internal fun VoicedProgression.albertiBass() = eachChord(beats = 4) { chord ->
    val (low, middle, high) = (chord.intervals.thinTo(3) + SEMITONES_PER_OCTAVE).take(3).map { chord.bass.inOctaveFrom(48) + it }
    listOf(low, high, middle, high, low, high, middle, high).forEachIndexed { index, key ->
        play(index * EIGHTH, EIGHTH, key, if (index % 4 == 0) SOFT else FAINT)
    }
    play(0, 4 * BEAT, chord.top.raisedTo(high + 3), ACCENT)
}

/** 앞의 두 음은 손을 떼지 않고 잡아 둔다. */
internal fun VoicedProgression.prelude() = eachChord(beats = 4) { chord ->
    val tones = chord.tones(5)
    for (half in listOf(0, 2 * BEAT)) {
        listOf(0, 1, 2, 3, 4, 2, 3, 4).forEachIndexed { index, tone ->
            val start = index * SIXTEENTH
            play(half + start, if (index < 2) 2 * BEAT - start else SIXTEENTH, tones[tone], if (index == 0) STRONG else NORMAL)
        }
    }
}

internal fun VoicedProgression.nocturne() = eachChord(beats = 4) { chord ->
    val wide = (chord.lowBass + 7..HIGHEST_KEY)
        .filter { it % SEMITONES_PER_OCTAVE in chord.pitchClasses }
        .fold(listOf(chord.lowBass)) { hand, key -> if (hand.size < 7 && key - hand.last() > 2) hand + key else hand }
    listOf(0, 1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1).forEachIndexed { index, tone ->
        val length = if (index == 0) 2 * BEAT else TRIPLET
        play(index * TRIPLET, length, wide[tone.coerceAtMost(wide.lastIndex)], if (index == 0) NORMAL else FAINT)
    }
    play(0, 4 * BEAT, chord.top.raisedTo(wide.last() + 1), ACCENT)
}

internal fun VoicedProgression.pulse() = eachChord(beats = 4) { chord ->
    repeat(8) { play(it * EIGHTH, EIGHTH * 5 / 8, chord.keys, if (it % 4 == 0) ACCENT else SOFT) }
}

/** 위에서 두 번째 음을 한 옥타브 내린다. */
internal fun VoicedProgression.openVoicing() = eachChord(beats = 4) { chord ->
    val close = if (chord.upper.size > 1) chord.upper else chord.upper + (chord.top + SEMITONES_PER_OCTAVE)
    strikeTwice(listOf(chord.lowBass) + close.dropLast(2) + (close[close.lastIndex - 1] - SEMITONES_PER_OCTAVE) + close.last())
}

internal fun NoteWriter.strikeTwice(keys: List<Int>) {
    play(0, 2 * BEAT, keys, STRONG)
    play(2 * BEAT, 2 * BEAT, keys, NORMAL)
}

/** 박마다 맨 아래 음을 맨 위로 올린다. */
internal fun VoicedProgression.inversions() = eachChord(beats = 4) { chord ->
    var keys = chord.intervals.thinTo(6).map { chord.bass.inOctaveFrom(52) + it }
    repeat(4) { beat ->
        play(beat * BEAT, BEAT, keys, if (beat == 0) STRONG else NORMAL)
        keys = keys.drop(1) + (keys.first() + SEMITONES_PER_OCTAVE)
    }
}

/** 첫 화음의 저음이 자리를 차지하므로 화음의 저음은 윗소리로 옮긴다. */
internal fun VoicedProgression.pedalPoint() = eachChord(beats = 4) { chord ->
    play(0, 4 * BEAT, chords.first().lowBass, ACCENT)
    val hasRoot = chord.upper.any { it.isSameNoteAs(chord.bass) }
    val upper = if (hasRoot) chord.upper else (chord.upper + chord.bass.inOctaveFrom(55)).sorted()
    repeat(4) { play(it * BEAT, BEAT, upper.thinTo(6), if (it == 0) NORMAL else SOFT) }
}

/** 뒤따르는 성부는 한 박 뒤, 한 옥타브 아래다. 화음이 바뀌기 전에 끝나야 앞 화음의 음이 남지 않는다. */
internal fun VoicedProgression.canon() = eachChord(beats = 4) { chord ->
    val ladder = chord.ladder(from = 67)
    listOf(0, 1, 2, 1, 3).forEachIndexed { index, rung ->
        val length = if (index == 4) BEAT else EIGHTH
        play(index * EIGHTH, length, ladder[rung], ACCENT)
        play(BEAT + index * EIGHTH, length, ladder[rung] - SEMITONES_PER_OCTAVE, NORMAL)
    }
}

internal fun VoicedProgression.contraryMotion() = eachChord(beats = 4) { chord ->
    val ladder = chord.ladder(from = 40)
    val middle = ladder.indexOfFirst { it >= 60 }.coerceAtLeast(1)
    listOf(0, 1, 2, 3, 4, 3, 2, 1).forEachIndexed { index, step ->
        val velocity = if (index % 4 == 0) STRONG else NORMAL
        play(index * EIGHTH, EIGHTH, ladder[(middle + step).coerceAtMost(ladder.lastIndex)], velocity)
        play(index * EIGHTH, EIGHTH, ladder[(middle - 1 - step).coerceAtLeast(0)], velocity)
    }
}

/** 화음을 못 내는 게임기 채널 하나가 음을 아주 빠르게 바꿔 화음처럼 들리게 한다. */
internal fun VoicedProgression.chipArpeggio() = eachChord(beats = 4) { chord ->
    val tones = if (chord.upper.size > 2) chord.upper.thinTo(5) else chord.tones(4).drop(1)
    val step = BEAT / 12
    play(0, 4 * BEAT, chord.lowBass, NORMAL)
    repeat(48) { play(it * step, step, tones[it % tones.size], if (it % 12 == 0) ACCENT else STRONG, gap = step / 10) }
}

internal fun VoicedProgression.octaveDoubling() = eachChord(beats = 4) { chord ->
    val withoutRoot = chord.upper.filterNot { it.isSameNoteAs(chord.bass) }
    val upper = (if (chord.upper.size > 3 && withoutRoot.size > 1) withoutRoot else chord.upper).thinTo(3)
    val doubled = upper.map { if (it > 84) it - SEMITONES_PER_OCTAVE else it + SEMITONES_PER_OCTAVE }
    play(0, 4 * BEAT, listOf(chord.lowBass, chord.lowBass + SEMITONES_PER_OCTAVE) + upper + doubled, ACCENT)
}
