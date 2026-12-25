package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.SkeletonNote
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs
import kotlin.math.roundToInt

/** 박의 네 칸이 시작하는 때. 흔들어 치면 앞의 두 칸이 박의 3분의 2를 차지한다. */
private val STRAIGHT_STEPS = List(STEPS_IN_BEAT) { it * SIXTEENTH }
private val SWUNG_STEPS = listOf(0, TRIPLET, 2 * TRIPLET, 5 * TRIPLET / 2)

/** 옮겨 가는 반음 수마다의 비용. 트라이톤과 7도는 부르기 어렵다. */
private val HOP_COSTS = listOf(0.5, 0.0, 0.0, 0.3, 0.3, 0.6, 2.6, 0.7, 1.3, 1.3, 3.2, 3.2, 1.3)

/** [bar] 의 [start] 번째 16분음표 칸부터 [length] 칸 동안 부르는 음. */
private data class TuneNote(val bar: TuneBar, val start: Int, val length: Int, val key: Int) {

    val end: Int get() = start + length

    /** 쉬지 않고 바로 이어지는가. */
    fun leadsTo(next: TuneNote): Boolean =
        if (bar === next.bar) end == next.start else end == bar.stepCount && next.start == 0
}

/** 리듬에 적힌 음 하나가 앉을 자리. [move] 는 [figureIn] 의 글자고, [goal] 은 리듬이 바라는 음이 음계 [notes] 의 몇째인지다. */
private class TunePlace(
    val bar: TuneBar,
    val move: Char,
    val start: Int,
    val length: Int,
    val chord: ChordVoices,
    val notes: List<Int>,
    val goal: Int,
    val options: List<Int>,
) {
    private val isHeld: Boolean get() = length >= STEPS_IN_BEAT

    fun isOutside(key: Int): Boolean = key % SEMITONES_PER_OCTAVE !in chord.tones

    /** 센박이나 긴 음은 화음에 앉기를 바란다. 기대었다 내려오는 음은 일부러 벗어난 것이다. */
    fun ownCost(key: Int): Double {
        val isOutside = isOutside(key) && move != 'A'
        val isStrong = bar.isStrong(start)
        return (if (move == 'r') 0.0 else 0.8 * abs(notes.indexOf(key) - goal)) +
            (if (isOutside && isStrong) 0.5 else 0.0) +
            (if (isOutside && isHeld) 0.4 else 0.0) +
            (if ((isStrong || isHeld) && chord.rubs(key)) (if (isOutside) 2.4 else 1.0) else 0.0)
    }
}

/** 뼈대 음은 그대로 두고, 사이의 음은 리듬이 바라는 자리와 가까우면서 부르기 쉬운 길로 잇는다. */
internal fun VoicedProgression.sing(tune: Tune, bars: List<TuneBar>, isSwung: Boolean): SungTune {
    val skeleton = skeletonOf(bars, tune)
    val places = placesOf(tune, bars, skeleton)
    val notes = when (tune.ornament) {
        TuneOrnament.SKELETON_ONLY -> skeletonNotesOf(places, bars, skeleton)
        TuneOrnament.NORMAL -> easiestLine(places)
        TuneOrnament.RICH -> easiestLine(places).let { if (tune.rhythm.isBusy) it.ledIn(places) else it.filledIn(places) }
    }
    val stepTicks = if (isSwung) SWUNG_STEPS else STRAIGHT_STEPS
    return SungTune(
        notes = NoteWriter(offset = 0).apply { notes.forEach { play(it, stepTicks, tune.rhythm.isStaccato) } }.upper,
        skeleton = bars.zip(skeleton) { bar, key ->
            SkeletonNote(bar.startTick, bar.endTick, key, bar.choices, chordIndices = bar.chords.map { it.source.link }.distinct())
        },
    )
}

/** 스타카토는 한 박보다 짧은 음을 적힌 길이의 절반만 울린다. */
private fun NoteWriter.play(note: TuneNote, stepTicks: List<Int>, isStaccato: Boolean) {
    fun tickOf(step: Int) = note.bar.startTick + step / STEPS_IN_BEAT * BEAT + stepTicks[step % STEPS_IN_BEAT]
    val start = tickOf(note.start)
    // 8분의 7박을 흔들어 부르면 마지막 음이 마디를 넘는다.
    val length = minOf(tickOf(note.end), note.bar.endTick) - start
    val velocity = if (note.start == 0) ACCENT else if (note.bar.isStrong(note.start)) STRONG else NORMAL
    val isShort = isStaccato && note.length < STEPS_IN_BEAT
    play(start, length, note.key, velocity, gap = if (isShort) length / 2 else minOf(RELEASE, length / 2))
}

private fun VoicedProgression.placesOf(tune: Tune, bars: List<TuneBar>, skeleton: List<Int>): List<TunePlace> {
    val parts = tune.partsFor(bars)
    val scales = bars.flatMap { it.chords }.distinct().associateWith { scaleOver(it.bass % SEMITONES_PER_OCTAVE, it.tones, scale) }
    return bars.flatMapIndexed { index, bar ->
        val home = skeleton[index]
        val next = skeleton.getOrElse(index + 1) { home }
        // 뒤에 이은 뼈대까지 보고 부를 높이를 정하면, 화음을 이을 때마다 앞서 듣던 음이 달라진다.
        val range = (tune.skeleton + skeleton.take(index + 2)).let { it.min() - 6..it.max() + 4 }
        val notesByChord = bar.chords.associateWith { chord -> range.filter { it % SEMITONES_PER_OCTAVE in scales.getValue(chord) } }
        val figure = tune.rhythm.figureIn(bar, parts[index], tune.isFlipped)
        figure.indices.filter { figure[it] !in "-." }.map { start ->
            val chord = bar.chordAt(bar.startTick + start * SIXTEENTH)
            val notes = notesByChord.getValue(chord)
            TunePlace(
                bar = bar,
                move = figure[start],
                start = start,
                length = 1 + figure.drop(start + 1).takeWhile { it == '-' }.length,
                chord = chord,
                notes = notes,
                goal = notes.goalOf(figure[start], chord, home, next, progress = start / bar.stepCount.toDouble()),
                options = if (start == figure.indexOf('0')) listOf(home) else notes,
            )
        }
    }
}

/** 리듬의 글자 [move] 가 바라는 음이 음계의 몇째인가. [progress] 는 마디가 얼마나 지났는지다. */
private fun List<Int>.goalOf(move: Char, chord: ChordVoices, home: Int, next: Int, progress: Double): Int {
    fun isTone(index: Int) = this[index] % SEMITONES_PER_OCTAVE in chord.tones
    val base = indices.filter(::isTone).minBy { abs(this[it] - home) }
    fun leap(towards: IntProgression, otherwise: Int) = towards.firstOrNull { isTone(it) && abs(this[it] - home) >= 3 } ?: otherwise
    return when (move) {
        'u', 'A' -> base + 1
        'd' -> base - 1
        'H' -> leap(base + 1..lastIndex, otherwise = base + 2)
        'L' -> leap(base - 1 downTo 0, otherwise = base - 2)
        '>' -> (base + (indexOfNearest(next) - base) * progress.coerceAtLeast(0.5)).roundToInt()
        else -> base
    }.coerceIn(indices)
}

private fun easiestLine(places: List<TunePlace>): List<TuneNote> {
    val keys = cheapestPath(places.map { it.options }) { index, path, key ->
        places[index].ownCost(key) + (path?.let { hopCost(places[index - 1], it, places[index], key) } ?: 0.0)
    }
    return places.zip(keys) { place, key -> TuneNote(place.bar, place.start, place.length, key) }
}

/** 화음 밖의 음은 한 걸음으로 떠나야 풀린 것으로 들리고, 크게 뛴 뒤에는 되돌아와야 부르기 쉽다. */
private fun hopCost(from: TunePlace, path: KeyPath, to: TunePlace, key: Int): Double {
    val hop = key - path.key
    val lastHop = path.previous?.let { path.key - it.key }
    val isRepeat = to.move == 'r'
    val isLeavingOutside = from.isOutside(path.key)
    return (HOP_COSTS.getOrNull(abs(hop)) ?: 9.0) +
        (if (!isRepeat) 0.0 else if (hop == 0) -0.5 else 2.5) +
        (if (isLeavingOutside && abs(hop) > 2) 2.2 else 0.0) +
        (if (isLeavingOutside && hop == 0 && !isRepeat && from.bar === to.bar) 0.5 else 0.0) +
        (if (hop == 0 && lastHop == 0) 1.1 else 0.0) +
        (if (lastHop != null && abs(lastHop) >= 5 && abs(hop) > 2 && (hop > 0) == (lastHop > 0)) 1.6 else 0.0)
}

/** 뼈대 음만 마디 끝까지 끈다. 두 마디마다 한 박 숨을 쉬고, 짧게 남은 마디에서는 절반만 쉰다. */
private fun skeletonNotesOf(places: List<TunePlace>, bars: List<TuneBar>, skeleton: List<Int>): List<TuneNote> =
    bars.mapIndexed { index, bar ->
        val start = places.first { it.bar === bar && it.move == '0' }.start
        val space = bar.stepCount - start
        TuneNote(bar, start, length = if (index % 2 == 1) space - minOf(STEPS_IN_BEAT, space / 2) else space, skeleton[index])
    }

/** 긴 음 뒤에 바로 다음 음이 이어지면 끝을 쪼개 채운다. 서너 걸음 떨어진 음으로는 지나가고, 아니면 이웃음을 스치고 돌아온다. */
private fun List<TuneNote>.filledIn(places: List<TunePlace>): List<TuneNote> = flatMapIndexed { index, note ->
    val next = getOrNull(index + 1)
    if (next == null || note.length < STEPS_IN_BEAT || !note.leadsTo(next)) return@flatMapIndexed listOf(note)
    val hop = next.key - note.key
    val notes = places[index].notes
    val between = if (hop < 0) notes.lastOrNull { it < note.key } else notes.firstOrNull { it > note.key }
    val held = note.copy(length = note.length - 2)
    when {
        between == null -> listOf(note)
        abs(hop) in 3..5 -> listOf(held, note.copy(start = held.end, length = 2, key = between))
        else -> listOf(held, note.copy(start = held.end, length = 1, key = between), note.copy(start = held.end + 1, length = 1))
    }
}

/** 박마다 바로 앞 칸에서 이웃음을 짧게 거쳐 들어간다. 방금 부른 음과 같으면 건너편 이웃이다. */
private fun List<TuneNote>.ledIn(places: List<TunePlace>): List<TuneNote> = flatMapIndexed { index, note ->
    val next = getOrNull(index + 1)
    val isTied = next != null && note.leadsTo(next)
    if (next == null || next.start % STEPS_IN_BEAT != 0 || (isTied && note.length == 1)) return@flatMapIndexed listOf(note)
    val notes = places[index + 1].notes
    val neighbors = listOf(notes.lastOrNull { it < next.key }, notes.firstOrNull { it > next.key })
    val key = (if (note.key > next.key) neighbors.asReversed() else neighbors).firstOrNull { it != null && it != note.key }
        ?: return@flatMapIndexed listOf(note)
    val (bar, end) = if (next.start == 0) note.bar to note.bar.stepCount else next.bar to next.start
    listOf(if (isTied) note.copy(length = note.length - 1) else note, TuneNote(bar, start = end - 1, length = 1, key))
}
