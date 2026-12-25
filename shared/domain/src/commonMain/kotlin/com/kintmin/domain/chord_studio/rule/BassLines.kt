package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

/** 걸어 다니는 베이스가 오르내리는 건반. 더 높으면 속소리와 섞인다. */
private val WALKING_KEYS = LOWEST_KEY..55

/** 치는 방식이 정한 베이스만 [line] 으로 바꾼 것. [beatsPerBar] 는 그 방식의 박자다. */
internal fun VoicedProgression.withBass(phrase: Phrase, line: ChordBassLine, beatsPerBar: Int): Phrase {
    val ends = phrase.chords.drop(1).map { it.startTick } + phrase.endTick
    val bass = phrase.chords.zip(ends).flatMapIndexed { index, (cue, end) ->
        val span = BassSpan(cue.chord, length = end - cue.startTick, beatsPerBar)
        NoteWriter(cue.startTick).apply {
            when (line) {
                ChordBassLine.ROOT_AND_FIFTH -> playRootAndFifth(span)
                ChordBassLine.TENTHS -> playTenths(span)
                ChordBassLine.WALKING -> walk(span, keys = walkingKeysOf(span, next = phrase.chords.getOrNull(index + 1)?.chord))
            }
        }.bass
    }
    return Phrase(bass, phrase.upper, phrase.chords, phrase.endTick)
}

/** [chord] 하나가 [length] 동안 울릴 때의 박과 센박. */
private class BassSpan(val chord: ChordVoices, private val length: Int, beatsPerBar: Int) {

    private val groups: List<List<Int>> = beatGroupsIn(beatsPerBar).let { groups ->
        List(length / groups.sumOf { it.sum() } + 1) { groups }.flatten()
    }
    val beats: List<Beat> = groups.flatten().toBeats().cut()
    val strongBeats: List<Beat> = groups.map { it.sum() }.toBeats().cut()

    /** 번갈아 짚을 자리. 센박이 하나뿐이면 그 안에서 둘로 나눠야 두 음이 다 들린다. */
    val strikes: List<Beat>
        get() {
            if (strongBeats.size > 1 || beats.size == 1) return strongBeats
            val middle = beats[(beats.size + 1) / 2].start
            return listOf(Beat(0, middle), Beat(middle, length - middle))
        }

    private fun List<Beat>.cut() = filter { it.start < length }.map { it.copy(length = minOf(it.length, length - it.start)) }
}

/** 5도는 되도록 아래에서 짚어야 근음이 받쳐 주는 음으로 들린다. */
private fun NoteWriter.playRootAndFifth(span: BassSpan) {
    val chord = span.chord
    val above = chord.bass + chord.lowFifth - chord.lowBass
    val fifth = if (above - SEMITONES_PER_OCTAVE >= LOWEST_KEY) above - SEMITONES_PER_OCTAVE else above
    span.strikes.forEachIndexed { index, (start, length) ->
        playBass(start, length, if (index % 2 == 0) chord.bass else fifth, if (index % 2 == 0) STRONG else NORMAL)
    }
}

/** 센박마다 8분음표로 오르고, 남는 동안은 꼭대기 음을 끈다. */
private fun NoteWriter.playTenths(span: BassSpan) {
    val chord = span.chord
    val steps = listOf(chord.lowBass, chord.lowFifth, chord.lowBass + SEMITONES_PER_OCTAVE, chord.lowTenth)
    span.strongBeats.forEach { (start, length) ->
        val keys = steps.take((length / EIGHTH).coerceAtLeast(1))
        keys.forEachIndexed { index, key ->
            val step = index * EIGHTH
            playBass(start + step, if (index == keys.lastIndex) length - step else EIGHTH, key, if (index == 0) STRONG else NORMAL)
        }
    }
}

private fun NoteWriter.walk(span: BassSpan, keys: List<Int>) = span.beats.zip(keys) { beat, key ->
    playBass(beat.start, beat.length, key, if (span.strongBeats.any { it.start == beat.start }) STRONG else NORMAL)
}

/**
 * 첫 박은 화음의 베이스를, 끝 박은 [next] 의 베이스 바로 옆을 짚고, 그 사이는 음계를 한 걸음씩 걷거나 화음의 음으로 건너뛴다. 뒤에 올
 * 화음이 없으면 화음의 음에서 멈춘다.
 */
private fun VoicedProgression.walkingKeysOf(span: BassSpan, next: ChordVoices?): List<Int> {
    val chord = span.chord
    val walk = scaleOver(chord.bass % SEMITONES_PER_OCTAVE, chord.tones, scale)
    fun isTone(key: Int) = key % SEMITONES_PER_OCTAVE in chord.tones
    val options = span.beats.indices.map { index ->
        when {
            index == 0 -> listOf(chord.bass)
            index < span.beats.lastIndex -> WALKING_KEYS.filter { it % SEMITONES_PER_OCTAVE in walk }
            next != null -> listOf(-2, -1, 1, 2).map { next.bass + it }.filter { it in WALKING_KEYS && it != chord.bass }
            else -> WALKING_KEYS.filter(::isTone)
        }
    }
    return cheapestPath(options) { index, path, key ->
        val isStrong = span.strongBeats.any { it.start == span.beats[index].start }
        val isApproach = index == options.lastIndex && next != null
        val outsideCost = when {
            isTone(key) -> 0.0
            // 반음으로 다가가는 음은 음계 밖이어도 끌려가는 힘으로 들린다.
            isApproach -> if (abs(key - checkNotNull(next).bass) == 1 || key % SEMITONES_PER_OCTAVE in walk) 0.0 else 1.0
            else -> if (isStrong) 2.0 else 0.3
        }
        outsideCost + (path?.let { walkCost(it, key) } ?: 0.0)
    }
}

/** 한 걸음이나 화음 안의 한 칸으로 이어야 걷는 것으로 들린다. 두 박 앞의 음으로 되돌아가면 제자리에서 맴돈다. */
private fun walkCost(path: KeyPath, key: Int): Double {
    val hop = key - path.key
    val lastHop = path.previous?.let { path.key - it.key } ?: 0
    val turnCost = if (hop == -lastHop) 1.2 else if (hop * lastHop < 0) 0.3 else 0.0
    return turnCost + when (abs(hop)) {
        0 -> 9.0
        1, 2 -> 0.0
        3, 4 -> 0.3
        5, 7 -> 0.7
        12 -> 1.5
        6 -> 3.0
        else -> 4.0
    }
}
