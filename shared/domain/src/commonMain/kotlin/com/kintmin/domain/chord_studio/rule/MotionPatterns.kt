package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 화음마다 제 길이만큼 울리고, 그 길이가 한 번에 누르는 것보다 길면 다시 친다. */
internal fun VoicedProgression.block() = eachChordIndexed({ it.length }) { _, chord ->
    for (start in 0 until chord.length step holdTick) {
        play(start, minOf(holdTick, chord.length - start), chord, if (start == 0) STRONG else NORMAL)
    }
}

internal fun VoicedProgression.upward() = sweep { it }

internal fun VoicedProgression.downward() = sweep { it.asReversed() }

/** 한 마디를 둘로 나눠 두 번 훑는다. */
private fun VoicedProgression.sweep(order: (List<Int>) -> List<Int>) = eachChord { chord ->
    val keys = order(chord.tones(bar / EIGHTH))
    playBass(0, bar, chord.bass, NORMAL)
    repeat(bar / SIXTEENTH) {
        play(it * SIXTEENTH, SIXTEENTH, keys[it % keys.size], if (it % keys.size == 0) ACCENT else SOFT)
    }
}

/** 베이스가 첫 칸을 딛고 나머지가 오르내린다. 음이 많은 화음도 빠뜨리지 않고 모두 지난다. */
internal fun VoicedProgression.upAndDown() = eachChord { chord ->
    val tones = chord.tones(chord.upper.size.coerceAtLeast(beatsPerBar))
    val wave = tones + tones.subList(1, tones.lastIndex).asReversed()
    val step = if (tones.size > beatsPerBar) SIXTEENTH else EIGHTH
    playBass(0, bar, chord.bass, ACCENT)
    for (index in 1 until bar / step) {
        play(index * step, step, wave[(index - 1) % wave.size], if (isStrong(index * step)) ACCENT else SOFT)
    }
}

/** 속소리가 음형을 되풀이하는 동안 맨 윗소리가 가락을 부른다. */
internal fun VoicedProgression.albertiBass() = eachChord { chord ->
    val (low, middle, high) = chord.innerTones(3)
    strongBeats.forEach { (start, length) -> playBass(start, length, chord.bass, NORMAL) }
    albertiFigure(low, middle, high).forEachIndexed { index, key ->
        play(index * EIGHTH, EIGHTH, key, if (isStrong(index * EIGHTH)) SOFT else FAINT)
    }
    play(0, bar, chord.top, ACCENT)
}

/** 센박의 낮은 음 뒤로 높은 음과 가운데 음을 오가는 한 마디. 8분음표마다 하나씩이다. */
internal fun VoicedProgression.albertiFigure(low: Int, middle: Int, high: Int): List<Int> = strongBeats.flatMap { (_, length) ->
    List(length / EIGHTH) { index -> if (index == 0) low else if (index % 2 == 0) middle else high }
}

/** 베이스와 그다음 음은 손을 떼지 않고 잡아 둔 채 나머지 셋을 돈다. */
internal fun VoicedProgression.prelude() = eachChord { chord ->
    val tones = chord.tones(4)
    for ((start, length) in strongBeats) {
        playBass(start, length, chord.bass, STRONG)
        play(start + SIXTEENTH, length - SIXTEENTH, tones.first(), NORMAL)
        for (index in 2 until length / SIXTEENTH) {
            play(start + index * SIXTEENTH, SIXTEENTH, tones[1 + (index - 2) % 3], NORMAL)
        }
    }
}

/**
 * 왼손이 가장 낮은 옥타브의 베이스에서 두 옥타브 넘게 오르내리고, 그 위에서 맨 윗소리를 길게 끈다. 멜로디가 있으면 맨 윗소리는
 * 거기 내주고 왼손도 그 아래에서 돌아선다.
 */
internal fun VoicedProgression.nocturne() = eachChord { chord ->
    // 보이싱이 덜어 낸 음까지 짚어야 갈 데가 모자라지 않는다.
    val tones = (chord.lowBass + 1..voicer.ceiling).filter { it % SEMITONES_PER_OCTAVE in chord.tones }
    val wide = tones.filter { it >= chord.lowBass + 7 }
        .fold(emptyList<Int>()) { hand, key -> if (hand.size < 6 && (hand.isEmpty() || key - hand.last() > 2)) hand + key else hand }
        .takeIf { it.size > 1 } ?: tones
    val thirds = beats.flatMap { (start, length) -> List(3) { Beat(start + it * length / 3, length / 3) } }
    val hand = wide.take((thirds.size + 1) / 2)
    val wave = hand + hand.drop(1).dropLast(1).asReversed()
    val hasTop = voicer.melodyBottom == null
    playBass(0, 2 * BEAT, chord.lowBass, STRONG)
    // 맨 윗소리를 내주면 왼손만 남으므로, 그만큼 세게 쳐야 멜로디와의 크기가 맞는다.
    val velocity = if (hasTop) FAINT else STRONG
    thirds.drop(1).forEachIndexed { index, (start, length) -> play(start, length, wave[index % wave.size], velocity) }
    if (hasTop) play(0, bar, chord.top.raisedTo(wide.last() + 1), ACCENT)
}

internal fun VoicedProgression.pulse() = eachChord { chord ->
    repeat(bar / EIGHTH) { play(it * EIGHTH, EIGHTH * 5 / 8, chord, if (isStrong(it * EIGHTH)) ACCENT else SOFT) }
}

/** 박마다 맨 아래 음을 맨 위로 올리고, 베이스는 그때의 맨 아래 음을 짚는다. */
internal fun VoicedProgression.inversions() = eachChord { chord ->
    var keys = chord.intervals.thinTo(6).map { chord.bass.inOctaveFrom(52) + it }
    beats.forEach { (start, length) ->
        val velocity = if (start == 0) STRONG else NORMAL
        playBass(start, length, keys.first().inOctaveFrom(41), velocity)
        play(start, length, keys, velocity)
        keys = keys.drop(1) + (keys.first() + SEMITONES_PER_OCTAVE)
    }
}

/** 첫 화음의 베이스가 자리를 차지하므로 화음의 근음은 윗소리로 옮긴다. */
internal fun VoicedProgression.pedalPoint() = eachChord { chord ->
    val keys = VoicedKeys(chords.first().lowBass, chord.upper)
    val hasRoot = chord.upper.any { it.isSameNoteAs(chord.bass) }
    val upper = (if (hasRoot) keys else keys.inserting(chord.bass)).upper
    playBass(0, bar, keys.bass, ACCENT)
    beats.forEach { (start, length) -> play(start, length, upper, if (start == 0) NORMAL else SOFT) }
}

/** 뒤따르는 성부는 한 박 뒤, 한 옥타브 아래다. 화음이 바뀌기 전에 끝나야 앞 화음의 음이 남지 않는다. */
internal fun VoicedProgression.canon() = eachChord { chord ->
    val ladder = chord.ladder(from = 67)
    val oneBar = MelodyScore.ticksPerBarOf(beatsPerBar)
    val rungs = if (oneBar < 4 * BEAT) listOf(0, 1, 3) else listOf(0, 1, 2, 1, 3)
    playBass(0, bar, chord.bass, SOFT)
    for (start in 0 until bar step oneBar) {
        rungs.forEachIndexed { index, rung ->
            val length = if (index == rungs.lastIndex) BEAT else EIGHTH
            play(start + index * EIGHTH, length, ladder[rung], ACCENT)
            play(start + BEAT + index * EIGHTH, length, ladder[rung] - SEMITONES_PER_OCTAVE, NORMAL)
        }
    }
}

/** 가온다를 사이에 두고 윗소리가 오르는 만큼 베이스가 내려간다. */
internal fun VoicedProgression.contraryMotion() = eachChord { chord ->
    val ladder = chord.ladder(from = 40)
    val middle = ladder.indexOfFirst { it >= MIDDLE_C }.coerceAtLeast(1)
    val count = bar / EIGHTH
    repeat(count) { index ->
        val step = minOf(index, count - index)
        val velocity = if (isStrong(index * EIGHTH)) STRONG else NORMAL
        play(index * EIGHTH, EIGHTH, ladder[(middle + step).coerceAtMost(ladder.lastIndex)], velocity)
        playBass(index * EIGHTH, EIGHTH, ladder[(middle - 1 - step).coerceAtLeast(0)], velocity)
    }
}

/** 화음을 못 내는 게임기 채널 하나가 음을 아주 빠르게 바꿔 화음처럼 들리게 한다. */
internal fun VoicedProgression.chipArpeggio() = eachChord { chord ->
    val tones = chord.tones(chord.upper.size.coerceIn(3, 5))
    val step = BEAT / 12
    playBass(0, bar, chord.bass, NORMAL)
    repeat(bar / step) { play(it * step, step, tones[it % tones.size], if (it % 12 == 0) ACCENT else STRONG, gap = step / 10) }
}
