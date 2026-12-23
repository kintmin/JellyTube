package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordCue
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.PI
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sin

/** 첫 화음의 모양을 화음이 바뀌어도 그대로 되풀이한다. */
internal fun VoicedProgression.ostinato() = eachChord(beats = 4) { chord ->
    val figure = chords.first().tones(4).let { listOf(it[1], it[3], it[2], it[3]) }
    play(0, 4 * BEAT, chord.lowBass, ACCENT)
    repeat(8) { play(it * EIGHTH, EIGHTH, figure[it % 4], if (it % 4 == 0) STRONG else SOFT) }
}

/** 같은 여덟 박을 한쪽은 열여섯, 다른 쪽은 열일곱으로 나눈다. */
internal fun VoicedProgression.phase() = eachChord(beats = 8) { chord ->
    val figure = chord.tones(chord.full.size.coerceAtLeast(4)).chunked(4).flatMap { four ->
        listOf(0, 2, 1, 3).mapNotNull(four::getOrNull)
    }
    for (count in listOf(16, 17)) {
        repeat(count) {
            play(it * 8 * BEAT / count, 8 * BEAT / count, figure[it % figure.size], if (it % figure.size == 0) ACCENT else SOFT)
        }
    }
}

/** 열두 음의 줄. 화음에 나온 순서대로 세우고 나오지 않은 음을 뒤에 채운다. 음마다 그 음이 온 화음을 함께 담는다. */
private fun VoicedProgression.toneRow(): List<Pair<Int, Int>> {
    val heard = chords.flatMap { chord -> chord.keys.map { it % SEMITONES_PER_OCTAVE to chord.source } }.distinctBy { it.first }
    val missing = List(SEMITONES_PER_OCTAVE) { (tonic + it) % SEMITONES_PER_OCTAVE } - heard.map { it.first }.toSet()
    return heard + missing.map { it to heard.last().second }
}

/** 줄을 한 번 가고 그대로 되짚어 온다. */
internal fun VoicedProgression.twelveToneRow(): Phrase {
    val octaves = listOf(0, 1, 0, -1)
    val row = toneRow().mapIndexed { index, (note, source) -> 60 + note + octaves[index % 4] * SEMITONES_PER_OCTAVE to source }
    val length = if (chords.size > 1) EIGHTH else SIXTEENTH
    val steps = row + row.asReversed()
    return Phrase(
        notes = NoteWriter(offset = 0).apply {
            steps.forEachIndexed { index, (key, _) -> play(index * length, length, key, if (index % row.size == 0) ACCENT else NORMAL) }
        }.notes,
        cues = steps.mapIndexed { index, (_, source) -> ChordCue(index * length, source) },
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
        notes = row.mapIndexed { index, (note, _) ->
            val key = 60 + note + octaves[values[index] % 3] * SEMITONES_PER_OCTAVE
            MelodyNote(starts[index], lengths[index], key, velocity = 41 + 7 * values[values.lastIndex - index])
        },
        cues = row.mapIndexed { index, (_, source) -> ChordCue(starts[index], source) },
    )
}

/** 화음의 음을 뽑는 차례와 음마다의 길이를 우연에 맡긴다. 모두 뽑은 뒤에야 다시 섞는다. */
internal fun VoicedProgression.aleatoric() = eachChord(beats = 4) { chord ->
    var start = 0
    var bag = emptyList<Int>()
    while (start < 4 * BEAT) {
        bag = bag.ifEmpty { chord.tones(6).shuffled(random) }
        val length = (listOf(1, 2, 3, 4, 6).random(random) * SIXTEENTH).coerceAtMost(4 * BEAT - start)
        play(start, length, bag.first(), listOf(SOFT, NORMAL, ACCENT).random(random))
        bag = bag.drop(1)
        start += length
    }
}

/** 가운데로 갈수록 음이 나올 확률이 높아지고, 가운데 높이의 음이 더 자주 나온다. */
internal fun VoicedProgression.stochastic() = eachChord(beats = 4) { chord ->
    val ladder = chord.ladder(from = 48)
    play(0, 4 * BEAT, chord.lowBass, SOFT)
    repeat(16) {
        val density = 0.2 + 0.8 * sin(PI * (it + 0.5) / 16)
        if (random.nextDouble() < density) {
            val height = List(3) { random.nextDouble() }.average()
            play(it * SIXTEENTH, TRIPLET, ladder[(height * ladder.size).toInt()], listOf(SOFT, NORMAL, ACCENT).random(random))
        }
    }
}

/** 이웃한 세 칸이 다음 칸을 정하는 규칙 30. 칸은 화음의 음 여덟 개고, 화음이 바뀌어도 무늬는 이어진다. */
internal fun VoicedProgression.cellularAutomaton(): Phrase {
    var cells = List(8) { it == 4 }
    return eachChord(beats = 4) { chord ->
        val ladder = chord.ladder(from = 55)
        play(0, 4 * BEAT, chord.lowBass, NORMAL)
        repeat(8) { step ->
            val keys = ladder.zip(cells).filter { (_, isOn) -> isOn }.map { (key, _) -> key }
            play(step * EIGHTH, EIGHTH, keys, if (step % 4 == 0) STRONG else NORMAL)
            cells = List(8) { cells[(it - 1).mod(8)] != (cells[it] || cells[(it + 1) % 8]) }
        }
    }
}

/** 박을 느끼지 못하게 음을 고르지 않은 때에 하나씩 겹친다. */
internal fun VoicedProgression.ambient() = eachChord(beats = 8) { chord ->
    play(0, 8 * BEAT, chord.lowBass, SOFT)
    chord.upper.thinTo(5).zip(listOf(0.0, 0.9, 2.35, 3.5, 4.8)) { key, beat ->
        val start = (beat * BEAT).toInt()
        play(start, 8 * BEAT - start, key, FAINT)
    }
    val highest = if (chord.top > 84) chord.top - SEMITONES_PER_OCTAVE else chord.top + SEMITONES_PER_OCTAVE
    play(6 * BEAT, 2 * BEAT, highest, FAINT)
}

/** 저음의 배음 여덟 개. n 번째 배음은 진동수가 저음의 n 배다. */
internal fun VoicedProgression.harmonicSeries() = eachChord(beats = 6) { chord ->
    (1..8).forEach { partial ->
        val start = (partial - 1) * EIGHTH
        play(start, 6 * BEAT - start, chord.lowBass + (SEMITONES_PER_OCTAVE * log2(partial.toDouble())).roundToInt(), ACCENT - 7 * partial)
    }
}

/** 가락은 음계를 한 걸음씩 걷고, 종은 가락 바로 아래의 화음음만 울린다. 가락은 화음마다 오르기와 내리기를 번갈아 한다. */
internal fun VoicedProgression.tintinnabuli(): Phrase {
    var melody: Int? = null
    return eachChordIndexed(beats = 4) { index, chord ->
        val bells = chord.ladder(from = LOWEST_KEY)
        val walk = (bells + bells.zipWithNext { low, high -> tonesBetween(low, high) }.flatten()).sorted()
        play(0, 4 * BEAT, chord.lowBass, FAINT)
        repeat(4) { beat ->
            val previous = melody
            val key = when {
                previous == null -> bells.first { it > 66 }
                index % 2 == 0 -> walk.firstOrNull { it > previous } ?: walk.last { it < previous }
                else -> walk.last { it < previous }
            }
            val length = if (beat < 3) 2 * BEAT else BEAT
            play(beat * BEAT, length, key, ACCENT)
            play(beat * BEAT, length, bells.last { it < key }, NORMAL)
            melody = key
        }
    }
}
