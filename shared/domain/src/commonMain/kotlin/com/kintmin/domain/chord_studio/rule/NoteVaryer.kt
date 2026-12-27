package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.NoteVariation
import com.kintmin.domain.chord_studio.model.VariedNotes
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

/** [layerIndex] 번 레이어의 [indices] 를 통째로 바꿔 볼 수 있는 것들. 바꿔도 그대로인 변주는 들지 않는다. */
fun MelodyScore.variationsOf(layerIndex: Int, indices: Set<Int>): Map<NoteVariation, VariedNotes> {
    val layer = layers[layerIndex] as MelodyNoteLayer
    val picked = layer.notes.filterIndexed { index, _ -> index in indices }.ifEmpty { return emptyMap() }
    val kept = layer.notes.filterIndexed { index, _ -> index !in indices }
    val varyer = NoteVaryer(this, picked)
    return (if (layer.instrument.isDrums) DRUM_VARIATIONS else NoteVariation.entries).mapNotNull { variation ->
        val varied = varyer.vary(variation)?.takeIf { it.toSet() != picked.toSet() } ?: return@mapNotNull null
        val notes = kept + varied.withoutCovered().yieldingTo(kept)
        val score = copy(layers = layers.mapIndexed { index, it -> if (index == layerIndex) layer.copy(notes = notes) else it })
        variation to VariedNotes(score, indices = (kept.size until notes.size).toSet())
    }.toMap()
}

/** 드럼은 줄마다 다른 악기고 소리의 길이가 정해져 있어 때만 옮긴다. */
private val DRUM_VARIATIONS =
    listOf(NoteVariation.RETROGRADE, NoteVariation.DIMINUTION, NoteVariation.AUGMENTATION, NoteVariation.THINNED)

/** 고르지 않은 [kept] 와 같은 건반을 함께 누르면 비킨다. */
private fun List<MelodyNote>.yieldingTo(kept: List<MelodyNote>): List<MelodyNote> {
    val keptByKey = kept.groupBy { it.midi }
    return mapNotNull { note ->
        val same = keptByKey[note.midi].orEmpty()
        val next = same.filter { it.startTick > note.startTick }.minOfOrNull { it.startTick } ?: Int.MAX_VALUE
        when {
            same.any { note.startTick in it.startTick until it.endTick } -> null
            note.endTick <= next -> note
            else -> note.between(note.startTick, next - RELEASE)
        }
    }
}

/** [notes] 를 통째로 바꾼다. 때를 옮기는 변주는 화음이 바뀌는 데서 나눠, 옮긴 음이 다른 화음과 부딪치지 않게 한다. */
private class NoteVaryer(score: MelodyScore, private val notes: List<MelodyNote>) {

    private val bar: Int = score.ticksPerBar
    private val beats: Set<Int> = beatGroupsIn(score.beatsPerBar).flatten().toBeats().map { it.start % bar }.toSet()
    private val strongBeats: Set<Int> = beatGroupsIn(score.beatsPerBar).map { it.sum() }.toBeats().map { it.start % bar }.toSet()
    private val harmonies: List<Harmony> = score.harmoniesUntil(notes.maxOf { it.endTick })
    private val onsets: List<Int> = notes.map { it.startTick }.distinct().sorted()
    private val groups: List<Group> =
        notes.groupBy { harmonyAt(it.startTick) }.map { (harmony, notes) -> Group(notes.sortedBy { it.startTick }, harmony, score) }

    private fun harmonyAt(tick: Int): Harmony = harmonies.last { it.ticks.first <= tick }

    /** 한 화음 안의 음표. [start] 부터 [end] 까지는 그 음표들이 차지한 박이다. */
    private class Group(val notes: List<MelodyNote>, harmony: Harmony, score: MelodyScore) {
        val start: Int = maxOf(score.gridCellAt(notes.first().startTick, BEAT).first, harmony.ticks.first)
        val end: Int = minOf(score.gridCellAt(notes.maxOf { it.endTick } - 1, BEAT).last + 1, harmony.endTick)
        val middle: Int = (start + end) / 2
        val onsets: List<Int> = notes.map { it.startTick }.distinct()
    }

    /** 바꿀 수 없으면 null 이다. */
    fun vary(variation: NoteVariation): List<MelodyNote>? = when (variation) {
        NoteVariation.INVERSION -> inverted()
        NoteVariation.RETROGRADE -> groups.flatMap(::backwards)
        NoteVariation.DIMINUTION -> groups.takeIf { it.all(::canGoFaster) }?.flatMap(::twiceAsFast)
        NoteVariation.AUGMENTATION -> groups.flatMap(::halfAsFast)
        NoteVariation.ORNAMENTED -> ornamented()
        NoteVariation.THINNED -> groups.flatMap(::thinned)
        NoteVariation.FITTED_TO_CHORDS -> notes.map { it.fitted() }
        NoteVariation.OCTAVE_UP -> shiftedBy(SEMITONES_PER_OCTAVE)
        NoteVariation.OCTAVE_DOWN -> shiftedBy(-SEMITONES_PER_OCTAVE)
        NoteVariation.STACCATO -> notes.map { it.copy(lengthTick = maxOf(minOf(it.lengthTick, RELEASE), it.lengthTick / 2)) }
        NoteVariation.LEGATO -> notes.map(::heldToNext)
        NoteVariation.TOP_ONLY -> notes.groupBy { it.startTick }.values.map { chord -> chord.maxBy { it.midi } }
        NoteVariation.BOTTOM_ONLY -> notes.groupBy { it.startTick }.values.map { chord -> chord.minBy { it.midi } }
    }

    private fun shiftedBy(semitones: Int): List<MelodyNote>? =
        notes.map { it.copy(midi = it.midi + semitones) }.takeIf { moved -> moved.all { it.midi in MelodyNote.PITCH_RANGE } }

    private fun backwards(group: Group): List<MelodyNote> =
        group.notes.map { it.movedTo(group.start + group.end - group.shareEndOf(it)) }

    /** 끊어 친 음은 다음 음이 시작할 때까지, 떼느라 조금 일찍 끝낸 음은 뗀 데까지가 제 몫이다. 울린 길이만 보면 거꾸로 놓은 음이 박에서 벗어난다. */
    private fun Group.shareEndOf(note: MelodyNote): Int {
        val lines = onsets.filter { it > note.startTick } + end
        if (note.endTick <= lines.first()) return lines.first()
        return lines.firstOrNull { it in note.endTick..note.endTick + RELEASE } ?: minOf(note.endTick, end)
    }

    /** 16분음표보다 잘게 쪼개지면 음이 아니라 떨림으로 들린다. */
    private fun canGoFaster(group: Group): Boolean = group.onsets.zipWithNext { one, next -> next - one }.all { it >= EIGHTH }

    private fun twiceAsFast(group: Group): List<MelodyNote> {
        val faster = group.notes.map {
            it.copy(
                startTick = group.start + (it.startTick - group.start) / 2,
                lengthTick = (minOf(it.endTick, group.end) - it.startTick) / 2,
            )
        }
        return faster + faster.map { it.copy(startTick = it.startTick + group.middle - group.start) }
    }

    private fun halfAsFast(group: Group): List<MelodyNote> =
        group.notes.filter { it.startTick < group.middle }.ifEmpty { return group.notes }.map {
            val start = 2 * it.startTick - group.start
            it.movedTo(start, minOf(it.lengthTick * 2, group.end - start))
        }

    /** 가장 여린 자리에서 시작하는 음을 덜고, 앞 음이 덜어 낸 음의 끝까지 울린다. */
    private fun thinned(group: Group): List<MelodyNote> {
        val weakest = onsets.maxOf(::weaknessOf)
        val starts = group.onsets.filter { weaknessOf(it) < weakest }.ifEmpty { group.onsets.take(1) }
        return starts.zip(starts.drop(1) + Int.MAX_VALUE).flatMap { (start, next) ->
            val droppedEnd = group.notes.filter { it.startTick in start + 1 until next }.maxOfOrNull { it.endTick } ?: 0
            group.notes.filter { it.startTick == start }.map { it.copy(lengthTick = maxOf(it.endTick, droppedEnd) - start) }
        }
    }

    /** 마디의 처음이 0 이고, 여린 자리일수록 크다. */
    private fun weaknessOf(tick: Int): Int {
        val at = tick % bar
        return listOf(at == 0, at in strongBeats, at in beats, at % EIGHTH == 0, at % SIXTEENTH == 0, true).indexOf(true)
    }

    /** 고른 음들이 머물던 높이 안에서 음계를 따라 뒤집는다. */
    private fun inverted(): List<MelodyNote> {
        val scale = harmonyAt(onsets.first()).scale
        val keys = MelodyNote.PITCH_RANGE.filter { it % SEMITONES_PER_OCTAVE in scale }
        // 음계 밖의 음은 아래 음과 위 음의 가운데로 친다.
        val doubledSteps = notes.map { note -> keys.count { it < note.midi } + keys.count { it <= note.midi } }
        val mirror = (doubledSteps.min() + doubledSteps.max()) / 2 * 2
        return notes.zip(doubledSteps) { note, step ->
            val turned = mirror - step
            val key = (if (turned % 2 == 1) keys[turned / 2] else keys[turned / 2] - 1).coerceIn(MelodyNote.PITCH_RANGE)
            val wasTone = note.midi % SEMITONES_PER_OCTAVE in harmonyAt(note.startTick).tones.orEmpty()
            note.copy(midi = key, cents = -note.cents).fitted(isTone = wasTone)
        }
    }

    /** 옮겨 와서 센박을 맡게 된 음은 그때 울리는 화음에 앉힌다. */
    private fun MelodyNote.movedTo(start: Int, length: Int = lengthTick): MelodyNote =
        copy(startTick = start, lengthTick = length).let { if (start == startTick) it else it.fitted() }

    /**
     * 센박에서 시작하거나 한 박을 끄는 음과 [isTone] 인 음을 가장 가까운 화음의 음으로 옮긴다. 짧게 지나가는 음은 화음 밖이어도 이어져
     * 들리므로 음계에만 맞춘다. 화음을 모르는 데서는 그대로 둔다.
     */
    private fun MelodyNote.fitted(isTone: Boolean = false): MelodyNote {
        val harmony = harmonyAt(startTick)
        val tones = harmony.tones ?: return this
        val isHeavy = startTick % bar in strongBeats || lengthTick >= BEAT - RELEASE
        val allowed = if (isHeavy || isTone) tones else harmony.scale
        return copy(midi = MelodyNote.PITCH_RANGE.filter { it % SEMITONES_PER_OCTAVE in allowed }.minBy { abs(it - midi) }, cents = 0)
    }

    private fun heldToNext(note: MelodyNote): MelodyNote {
        val next = minOf(onsets.firstOrNull { it > note.startTick } ?: return note, harmonyAt(note.startTick).endTick)
        val gap = if (notes.any { it.startTick == next && it.midi == note.midi }) RELEASE else 0
        return note.copy(lengthTick = maxOf(note.lengthTick, next - gap - note.startTick))
    }

    /** 맨 윗소리에서 바로 이어지는 음의 끝을 쪼갠다. 서너 반음 떨어진 음으로는 지나가고, 아니면 이웃음을 스치고 돌아온다. */
    private fun ornamented(): List<MelodyNote> {
        val line = onsets.map { onset -> notes.filter { it.startTick == onset }.maxBy { it.midi } }
        return notes - line.toSet() + line.zipWithNext { note, next -> note.leadingTo(next) }.flatten() + line.last()
    }

    private fun MelodyNote.leadingTo(next: MelodyNote): List<MelodyNote> {
        val length = next.startTick - startTick
        val gap = next.startTick - endTick
        val hop = next.midi - midi
        val scale = harmonyAt(startTick).scale
        val between = (if (hop < 0) midi - 1 downTo 0 else midi + 1..MelodyNote.PITCH_RANGE.last)
            .firstOrNull { it % SEMITONES_PER_OCTAVE in scale }
        fun split(vararg pieces: Pair<Int, Int>): List<MelodyNote> {
            val starts = pieces.runningFold(startTick) { start, (_, ticks) -> start + ticks }
            return pieces.zip(starts) { (key, ticks), start ->
                copy(startTick = start, lengthTick = ticks - minOf(gap, ticks / 2), midi = key, cents = if (key == midi) cents else 0)
            }
        }
        return when {
            between == null || length < EIGHTH || gap !in 0..RELEASE -> listOf(this)
            length < BEAT -> split(midi to length - length / 2, between to length / 2)
            abs(hop) in 3..5 -> split(midi to length - EIGHTH, between to EIGHTH)
            else -> split(midi to length - EIGHTH, between to SIXTEENTH, midi to SIXTEENTH)
        }
    }
}
