package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.PI
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sin

/** 첫 화음의 모양을 화음이 바뀌어도 그대로 되풀이한다. */
internal fun VoicedProgression.ostinato() = eachChord { chord ->
    val (low, middle, high) = chords.first().tones(3)
    playBass(0, bar, chord.bass, ACCENT)
    albertiFigure(low, middle, high).forEachIndexed { index, key ->
        play(index * EIGHTH, EIGHTH, key, if (isStrong(index * EIGHTH)) STRONG else SOFT)
    }
}

/** 두 마디를 한쪽은 8분음표로, 다른 쪽은 하나 더 많게 나눈다. */
internal fun VoicedProgression.phase() = eachChord(length = 2 * bar) { chord ->
    val figure = chord.tones(chord.upper.size.coerceAtLeast(4)).chunked(4).flatMap { four ->
        listOf(0, 2, 1, 3).mapNotNull(four::getOrNull)
    }
    playBass(0, 2 * bar, chord.bass, NORMAL)
    val eighths = 2 * bar / EIGHTH
    for (count in listOf(eighths, eighths + 1)) {
        repeat(count) {
            play(it * 2 * bar / count, 2 * bar / count, figure[it % figure.size], if (it % figure.size == 0) ACCENT else SOFT)
        }
    }
}

/** 열두 음의 줄. 화음에 나온 순서대로 세우고 나오지 않은 음을 뒤에 채운다. 음마다 그 음이 온 화음을 함께 담는다. */
private fun VoicedProgression.toneRow(): List<Pair<Int, ChordVoices>> {
    val heard = chords.flatMap { chord -> chord.keys.all.map { it % SEMITONES_PER_OCTAVE to chord } }.distinctBy { it.first }
    val missing = List(SEMITONES_PER_OCTAVE) { (tonic + it) % SEMITONES_PER_OCTAVE } - heard.map { it.first }.toSet()
    return heard + missing.map { it to heard.last().second }
}

/** 줄을 한 번 가고 그대로 되짚어 온다. */
internal fun VoicedProgression.twelveToneRow(): Phrase {
    val octaves = listOf(0, 1, 0, -1)
    val row = toneRow().mapIndexed { index, (note, chord) -> 60 + note + octaves[index % 4] * SEMITONES_PER_OCTAVE to chord }
    val length = if (chords.size > 1) EIGHTH else SIXTEENTH
    val steps = row + row.asReversed()
    return Phrase(
        bass = emptyList(),
        upper = NoteWriter(offset = 0).apply {
            steps.forEachIndexed { index, (key, _) -> play(index * length, length, key, if (index % row.size == 0) ACCENT else NORMAL) }
        }.upper,
        chords = steps.mapIndexed { index, (_, chord) -> VoicedCue(index * length, chord) },
        endTick = steps.size * length,
    )
}

/** 줄의 값 0..11 이 길이를, 거꾸로 읽은 줄이 세기를 정한다. */
internal fun VoicedProgression.totalSerialism(): Phrase {
    val row = toneRow()
    val values = row.map { (note, _) -> (note - row.first().first).mod(SEMITONES_PER_OCTAVE) }
    val lengths = values.map { (it + 1) * SIXTEENTH / 2 }
    val starts = lengths.runningFold(0, Int::plus)
    val octaves = listOf(0, 1, -1)
    return Phrase(
        bass = emptyList(),
        upper = row.mapIndexed { index, (note, _) ->
            val key = 60 + note + octaves[values[index] % 3] * SEMITONES_PER_OCTAVE
            MelodyNote(starts[index], lengths[index], key, velocity = 41 + 7 * values[values.lastIndex - index])
        },
        chords = row.mapIndexed { index, (_, chord) -> VoicedCue(starts[index], chord) },
        // 가락은 박을 채워 부르므로, 박 가운데서 끝나면 가락의 끝이 화음의 끝을 넘는다.
        endTick = (starts.last() + BEAT - 1) / BEAT * BEAT,
    )
}

/** 화음의 음을 뽑는 차례와 음마다의 길이를 우연에 맡긴다. 모두 뽑은 뒤에야 다시 섞는다. */
internal fun VoicedProgression.aleatoric() = eachChord { chord ->
    playBass(0, bar, chord.bass, SOFT)
    var start = 0
    var bag = emptyList<Int>()
    while (start < bar) {
        bag = bag.ifEmpty { chord.tones(6).shuffled(random) }
        val length = (listOf(1, 2, 3, 4, 6).random(random) * SIXTEENTH).coerceAtMost(bar - start)
        play(start, length, bag.first(), listOf(SOFT, NORMAL, ACCENT).random(random))
        bag = bag.drop(1)
        start += length
    }
}

/** 가운데로 갈수록 음이 나올 확률이 높아지고, 가운데 높이의 음이 더 자주 나온다. */
internal fun VoicedProgression.stochastic() = eachChord { chord ->
    val ladder = chord.ladder(from = 55)
    playBass(0, bar, chord.bass, SOFT)
    val count = bar / SIXTEENTH
    repeat(count) {
        val density = 0.2 + 0.8 * sin(PI * (it + 0.5) / count)
        if (random.nextDouble() < density) {
            val height = List(3) { random.nextDouble() }.average()
            play(it * SIXTEENTH, TRIPLET, ladder[(height * ladder.size).toInt()], listOf(SOFT, NORMAL, ACCENT).random(random))
        }
    }
}

/** 이웃한 세 칸이 다음 칸을 정하는 규칙 30. 칸은 화음의 음 여덟 개고, 화음이 바뀌어도 무늬는 이어진다. */
internal fun VoicedProgression.cellularAutomaton(): Phrase {
    var cells = List(8) { it == 4 }
    return eachChord { chord ->
        val ladder = chord.ladder(from = 55)
        playBass(0, bar, chord.bass, NORMAL)
        repeat(bar / EIGHTH) { step ->
            val keys = ladder.zip(cells).filter { (_, isOn) -> isOn }.map { (key, _) -> key }
            play(step * EIGHTH, EIGHTH, keys, if (isStrong(step * EIGHTH)) STRONG else NORMAL)
            cells = List(8) { cells[(it - 1).mod(8)] != (cells[it] || cells[(it + 1) % 8]) }
        }
    }
}

/** 박을 느끼지 못하게 두 마디에 걸쳐 음을 고르지 않은 때에 하나씩 겹친다. */
internal fun VoicedProgression.ambient() = eachChord(length = 2 * bar) { chord ->
    playBass(0, 2 * bar, chord.bass, SOFT)
    chord.upper.thinTo(5).zip(listOf(0.0, 0.225, 0.5875, 0.875, 1.2)) { key, barsLater ->
        val start = (barsLater * bar).roundToInt()
        play(start, 2 * bar - start, key, FAINT)
    }
    val highest = if (chord.top > 84) chord.top - SEMITONES_PER_OCTAVE else chord.top + SEMITONES_PER_OCTAVE
    play(3 * bar / 2, bar / 2, highest, FAINT)
}

/** 베이스와 그 배음 일곱 개. n 번째 배음은 진동수가 베이스의 n 배다. */
internal fun VoicedProgression.harmonicSeries() = eachChord(length = 2 * bar) { chord ->
    playBass(0, 2 * bar, chord.bass, ACCENT)
    (2..8).forEach { partial ->
        val start = (partial - 1) * EIGHTH
        val semitones = SEMITONES_PER_OCTAVE * log2(partial.toDouble())
        val key = semitones.roundToInt()
        play(start, 2 * bar - start, chord.bass + key, ACCENT - 7 * partial, cents = ((semitones - key) * 100).roundToInt())
    }
}

/** 맨 윗소리가 반음의 절반씩 올라갔다 내려온다. 나머지를 길게 깔아 두어야 건반 사이의 음으로 들린다. */
internal fun VoicedProgression.quarterTones() = eachChord { chord ->
    playBass(0, bar, chord.bass, NORMAL)
    play(0, bar, chord.upper.dropLast(1).thinTo(3), FAINT)
    val count = bar / EIGHTH
    repeat(count) { index ->
        val quarters = minOf(index, count - index)
        play(index * EIGHTH, EIGHTH, chord.top + quarters / 2, if (index == 0) ACCENT else STRONG, cents = quarters % 2 * 50)
    }
}

/** 가락은 음계를 한 걸음씩 걷고, 종은 가락 바로 아래의 화음음만 울린다. 가락은 화음마다 오르기와 내리기를 번갈아 한다. */
internal fun VoicedProgression.tintinnabuli(): Phrase {
    var melody: Int? = null
    return eachChordIndexed { index, chord ->
        val bells = chord.ladder(from = LOWEST_KEY)
        val walk = (bells + bells.zipWithNext { low, high -> tonesBetween(low, high) }.flatten()).sorted()
        playBass(0, bar, chord.bass, SOFT)
        repeat(beatsPerBar) { beat ->
            val previous = melody
            val key = when {
                previous == null -> bells.first { it > 66 }
                index % 2 == 0 -> walk.firstOrNull { it > previous } ?: walk.last { it < previous }
                else -> walk.last { it < previous }
            }
            val length = if (beat < beatsPerBar - 1) 2 * BEAT else BEAT
            play(beat * BEAT, length, key, ACCENT)
            play(beat * BEAT, length, bells.last { it < key }, NORMAL)
            melody = key
        }
    }
}
