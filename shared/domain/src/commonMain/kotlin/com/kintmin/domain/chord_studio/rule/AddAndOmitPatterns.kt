package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

private fun NoteWriter.playUnderneath(bar: Int, chord: ChordVoices) =
    play(0, bar, listOf(chord.bass) + (chord.upper - chord.top).ifEmpty { chord.upper }.thinTo(3), FAINT)

/** 이어진 화음음을 한 박씩 딛고, 그 사이를 화음 밖의 음으로 메운다. */
internal fun VoicedProgression.passingTones() = eachChord { chord ->
    playUnderneath(bar, chord)
    val melody = chord.melodyLadder.windowed(beatsPerBar)
        .maxBy { tones -> tones.zipWithNext { low, high -> tonesBetween(low, high) }.count { it.isNotEmpty() } }
    melody.forEachIndexed { beat, key ->
        val between = melody.getOrNull(beat + 1)?.let { tonesBetween(key, it) }.orEmpty()
        val held = if (between.isEmpty()) BEAT else if (between.size > 2) SIXTEENTH else EIGHTH
        play(beat * BEAT, held, key, ACCENT)
        between.forEachIndexed { index, passing ->
            val length = (BEAT - held) / between.size
            play(beat * BEAT + held + index * length, length, passing, SOFT)
        }
    }
}

/** 두 음 사이를 온음 이하의 걸음으로 잇는 음들. 반음 걸음이 하나 섞이면 [VoicedProgression.scale] 에 가장 많이 드는 자리에 둔다. */
internal fun VoicedProgression.tonesBetween(low: Int, high: Int): List<Int> {
    val distance = high - low
    if (distance == 2) return listOf(low + 1)
    if (distance !in 3..11) return emptyList()
    val stepCount = (distance + 1) / 2
    return (0 until stepCount)
        .map { semitoneStep ->
            (1 until stepCount).map { step -> low + step * 2 - if (distance % 2 == 1 && step > semitoneStep) 1 else 0 }
        }
        .maxBy { tones -> tones.count { it % SEMITONES_PER_OCTAVE in scale } }
}

internal fun VoicedProgression.neighborTones() = eachChord { chord ->
    playUnderneath(bar, chord)
    chord.melodyLadder.filter { neighborOf(it, chord) != null }.take(bar / strongEvery).forEachIndexed { index, home ->
        val start = index * strongEvery
        play(start, EIGHTH, home, ACCENT)
        neighborOf(home, chord, isAbove = index == 0)?.let { play(start + EIGHTH, EIGHTH, it, NORMAL) }
        play(start + BEAT, strongEvery - BEAT, home, STRONG)
    }
}

/** 화음에 없는 바로 옆 음. 먼저 볼 쪽에 없으면 반대쪽에서 찾는다. */
internal fun VoicedProgression.neighborOf(key: Int, chord: ChordVoices, isAbove: Boolean = true): Int? =
    (stepsFrom(key, isAbove) + stepsFrom(key, !isAbove)).firstOrNull { it % SEMITONES_PER_OCTAVE !in chord.pitchClasses }

internal fun VoicedProgression.stepFrom(key: Int, isAbove: Boolean): Int = stepsFrom(key, isAbove).first()

/** 온음 이하로 떨어진 두 음. [VoicedProgression.scale] 에 든 것이 앞이다. */
private fun VoicedProgression.stepsFrom(key: Int, isAbove: Boolean): List<Int> =
    listOf(1, 2).map { if (isAbove) key + it else key - it }.sortedByDescending { it % SEMITONES_PER_OCTAVE in scale }

/** 바로크의 떨기는 윗음에서 시작한다. */
internal fun VoicedProgression.trill() = eachChord { chord ->
    playUnderneath(bar, chord)
    val above = stepFrom(chord.top, isAbove = true)
    val step = BEAT / 6
    val lastBeat = bar - BEAT
    repeat(lastBeat / step) {
        play(it * step, step, if (it % 2 == 0) above else chord.top, if (it % 2 == 0) STRONG else ACCENT, gap = step / 10)
    }
    play(lastBeat, BEAT, chord.top, STRONG)
}

/** 3도가 없는 화음은 가운데 음을 뺀다. */
internal fun VoicedProgression.omittedThird() = eachChord { chord ->
    val withoutThird = chord.upper.filterNot { (it - chord.bass) % SEMITONES_PER_OCTAVE in 3..4 }
    val remaining = when {
        withoutThird.isEmpty() -> listOf(chord.bass + SEMITONES_PER_OCTAVE)
        withoutThird.size == chord.upper.size && chord.upper.size > 1 -> chord.upper - chord.upper[(chord.upper.size - 1) / 2]
        else -> withoutThird
    }
    strikeTwice(bar, listOf(chord.lowBass, chord.bass) + remaining)
}

internal fun VoicedProgression.additiveProcess() = growing(1..beatsPerBar)

internal fun VoicedProgression.subtractiveProcess() = growing(beatsPerBar downTo 1)

/** 같은 음형을 [sizes] 만큼씩 잘라 이어 친다. */
private fun VoicedProgression.growing(sizes: IntProgression) = eachChord(length = sizes.sum() * EIGHTH) { chord ->
    sizes.flatMap { chord.tones(beatsPerBar).take(it).withIndex() }.forEachIndexed { index, (position, key) ->
        play(index * EIGHTH, EIGHTH, key, if (position == 0) ACCENT else SOFT)
    }
}
