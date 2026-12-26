package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 꾸미는 가락이 들리도록 나머지는 여리게 깔아 둔다. */
private fun NoteWriter.playUnderneath(bar: Int, chord: ChordVoices) {
    playBass(0, bar, chord.bass, SOFT)
    play(0, bar, chord.inner.thinTo(3), FAINT)
}

/** 이어진 화음음을 한 박씩 딛고, 그 사이를 화음 밖의 음으로 메운다. */
internal fun VoicedProgression.passingTones() = eachChord { chord ->
    playUnderneath(bar, chord)
    val melody = chord.melodyLadder(beats.size).windowed(beats.size)
        .maxBy { tones -> tones.zipWithNext { low, high -> tonesBetween(low, high) }.count { it.isNotEmpty() } }
    beats.zip(melody).forEachIndexed { index, (beat, key) ->
        val between = melody.getOrNull(index + 1)?.let { tonesBetween(key, it) }.orEmpty()
        val held = beat.length - if (between.isEmpty()) 0 else if (between.size > 2) BEAT - SIXTEENTH else BEAT - EIGHTH
        play(beat.start, held, key, ACCENT)
        between.forEachIndexed { step, passing ->
            val length = (beat.length - held) / between.size
            play(beat.start + held + step * length, length, passing, SOFT)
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
    chord.melodyLadder().filter { neighborOf(it, chord) != null }.zip(strongBeats).forEachIndexed { index, (home, strong) ->
        play(strong.start, EIGHTH, home, ACCENT)
        neighborOf(home, chord, isAbove = index == 0)?.let { play(strong.start + EIGHTH, EIGHTH, it, NORMAL) }
        play(strong.start + BEAT, strong.length - BEAT, home, STRONG)
    }
}

/** 화음에 없는 바로 옆 음. 먼저 볼 쪽에 없으면 반대쪽에서 찾는다. */
internal fun VoicedProgression.neighborOf(key: Int, chord: ChordVoices, isAbove: Boolean = true): Int? =
    (stepsFrom(key, isAbove) + stepsFrom(key, !isAbove)).firstOrNull { it !in chord }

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

/** 3도가 없는 화음은 가운데 음을 뺀다. 베이스가 3도를 짚고 있으면 근음으로 옮긴다. */
internal fun VoicedProgression.omittedThird() = eachChord { chord ->
    fun isThird(key: Int) = (key - chord.root).mod(SEMITONES_PER_OCTAVE) in 3..4
    val bass = if (isThird(chord.bass)) chord.root.inOctaveFrom(LOWEST_KEY) else chord.bass
    val withoutThird = chord.upper.filterNot(::isThird)
    val remaining = when {
        withoutThird.isEmpty() -> listOf(bass + SEMITONES_PER_OCTAVE)
        withoutThird.size == chord.upper.size && chord.upper.size > 1 -> chord.upper - chord.upper[(chord.upper.size - 1) / 2]
        else -> withoutThird
    }
    val hollow = VoicedKeys(bass, remaining)
    strikes.forEach { (start, length) ->
        val velocity = if (start == 0) STRONG else NORMAL
        playBass(start, length, hollow.bass, velocity)
        play(start, length, hollow.upper, velocity)
    }
}

internal fun VoicedProgression.additiveProcess() = growing(1..beatsPerBar)

internal fun VoicedProgression.subtractiveProcess() = growing(beatsPerBar downTo 1)

/** 같은 음형을 [sizes] 만큼씩 잘라 이어 친다. 베이스는 자른 데마다 새로 딛는다. */
private fun VoicedProgression.growing(sizes: IntProgression) = eachChord(length = sizes.sum() * EIGHTH) { chord ->
    val figure = chord.tones(beatsPerBar)
    sizes.fold(0) { start, size ->
        playBass(start, size * EIGHTH, chord.bass, NORMAL)
        figure.take(size).forEachIndexed { index, key -> play(start + index * EIGHTH, EIGHTH, key, if (index == 0) ACCENT else SOFT) }
        start + size * EIGHTH
    }
}
