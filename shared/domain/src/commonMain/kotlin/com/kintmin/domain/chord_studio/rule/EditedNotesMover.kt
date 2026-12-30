package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.EditedNotes
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.isMuddy
import kotlin.math.abs

/**
 * 반음 하나를 1 로 잰 비용. 화음 하나를 바꾼 6만 가지에서, 옮긴 음이 앱이 새로 친 것만큼만 움직이면서 새 화음으로 들리고 낮은 데서
 * 뭉개지지 않게 맞췄다.
 */
private const val CROWDED_COST = 6.0
private const val CROSSED_COST = 20.0
private const val MISSING_COST = 8.0
private const val MISSING_FRAME_COST = 4.0

/** 화음 하나가 울리는 동안. [bass] 는 거기서 베이스가 처음 치는 건반이고, 다른 부분에서는 화음의 근음이다. */
internal class ChordSpan(val ticks: IntRange, val chord: ChordVoices, val bass: Int) {

    fun meets(edit: EditedNotes): Boolean = ticks.first < edit.endTick && ticks.last >= edit.startTick

    fun isSameAs(edit: EditedNotes): Boolean = bass.isSameNoteAs(edit.bass) && chord.tones == edit.tones
}

/** 화음마다 울리는 동안. */
internal val PlayedChords.spans: List<ChordSpan> get() = spansFrom(lead = 0)

/** [role] 이 화음마다 치는 동안. 화음을 앞당겨 치는 방식이면 그만큼 먼저 시작한다. */
internal fun PlayedChords.spansOf(role: ChordRole): List<ChordSpan> = when (role) {
    ChordRole.CHORDS -> spansFrom(phrase.lead)
    ChordRole.BASS -> spans.map { span ->
        val firstBass = phrase.bass.filter { it.startTick in span.ticks }.minByOrNull { it.startTick }
        ChordSpan(span.ticks, span.chord, bass = firstBass?.midi ?: span.chord.bass)
    }
    ChordRole.TUNE -> spans
}

private fun PlayedChords.spansFrom(lead: Int): List<ChordSpan> {
    val starts = phrase.strikes.map { (it.startTick - lead).coerceAtLeast(0) } + phrase.endTick
    return phrase.strikes.mapIndexed { index, cue ->
        ChordSpan(starts[index] until starts[index + 1], cue.chord, bass = cue.chord.root.inOctaveFrom(LOWEST_KEY))
    }
}

/** [role] 의 손으로 고친 음표를 [played] 의 화음 위에 놓는다. 화음이 고칠 때와 같으면 그대로고, 다르면 새 화음의 음으로 옮긴다. */
internal class EditedNotesMover(private val played: PlayedChords, private val role: ChordRole) {

    private val endTick: Int = played.phrase.endTick
    private val spans: List<ChordSpan> = played.spansOf(role)

    /** 화음이 바뀌는 때와 끝. */
    private val turns: Set<Int> = spans.map { it.ticks.first }.toSet() + endTick

    /** 앱이 친 [notes] 에서 [edits] 가 있는 데만 손으로 고친 음표로 바꾼 것. */
    fun replaceIn(notes: List<MelodyNote>, edits: List<EditedNotes>): List<MelodyNote> {
        val untouched = (listOf(0) + edits.flatMap { listOf(it.startTick, it.endTick) } + endTick)
            .chunked(2) { (start, end) -> start until end }
        return untouched.flatMap { notes.playedIn(it) } + edits.flatMap(::move)
    }

    /** [ticks] 동안 치는 음. 화음이 이어지는 가운데서 고친 음표와 만나면, 걸친 음을 거기서 끊거나 다시 친다. */
    private fun List<MelodyNote>.playedIn(ticks: IntRange): List<MelodyNote> = mapNotNull { note ->
        val end = ticks.last + 1
        val from = if (ticks.first in turns) note.startTick else maxOf(note.startTick, ticks.first)
        val until = if (end in turns || note.endTick <= end) note.endTick else end - RELEASE
        if (from in ticks) note.cutTo(from, until) else null
    }

    private fun move(edit: EditedNotes): List<MelodyNote> {
        val keysOnSpans = spans.filter { it.meets(edit) }.map { it.ticks to keysOn(it, edit) }
        val notes = edit.notes.flatMap { note ->
            val keys = keysOnSpans.filter { (ticks, _) -> note.soundsIn(ticks) }
                .map { (ticks, keys) -> maxOf(ticks.first, note.startTick) to keys.getValue(note.midi) }
            // 화음이 바뀌어도 건반이 그대로면 이어 울린다.
            val strikes = keys.filterIndexed { index, (_, key) -> index == 0 || key != keys[index - 1].second }
            strikes.zip(strikes.drop(1).map { (next, _) -> next - RELEASE } + note.endTick) { (start, key), end ->
                note.cutTo(start, end)?.copy(midi = key)
            }.filterNotNull()
        }
        return (if (notes == edit.notes) notes else notes.withoutCovered())
            .struck(played.variation.dynamics.velocityScale / edit.dynamics.velocityScale)
    }

    /** [edit] 의 건반마다 [span] 에서 누를 건반. */
    private fun keysOn(span: ChordSpan, edit: EditedNotes): Map<Int, Int> {
        val keys = edit.notes.filter { it.soundsIn(span.ticks) }.map { it.midi }.distinct().sorted()
        if (keys.isEmpty()) return emptyMap()
        val lowest = minOf(LOWEST_KEY, keys.first()).coerceAtLeast(MelodyNote.PITCH_RANGE.first)
        // 베이스는 앱이 치는 베이스를 따라 옮겨 간다. 지속저음처럼 화음이 바뀌어도 머무는 베이스면 함께 머문다.
        val shift = if (role == ChordRole.BASS && !span.isSameAs(edit)) span.bass - edit.bass else 0
        val lift = when {
            keys.first() + shift < lowest -> (keys.first() + shift).inOctaveFrom(lowest) - keys.first()
            keys.last() + shift > HIGHEST_KEY -> (keys.last() + shift).onKeyboard() - keys.last()
            else -> shift
        }
        if (!span.isSameAs(edit)) return keys.zip(keysOn(span, edit, keys, lift, lowest)).toMap()
        // 건반 끝에서 끝까지 고친 것은 통째로 옮겨도 한쪽이 벗어난다.
        return keys.associateWith { key -> (key + lift).let { if (it > HIGHEST_KEY) it.onKeyboard() else it.raisedTo(lowest) } }
    }

    private fun keysOn(span: ChordSpan, edit: EditedNotes, keys: List<Int>, lift: Int, lowest: Int): List<Int> {
        val from = chordOn(edit.bass, edit.tones)
        val to = chordOn(span.bass, span.chord.tones)
        val isChords = role == ChordRole.CHORDS
        val highest = if (isChords) maxOf(played.progression.voicer.ceiling, keys.last(), lowest + SEMITONES_PER_OCTAVE) else HIGHEST_KEY
        val wanted = if (isChords) to.intervalsLike(from, keys) else to.intervals
        val scale = scaleOver(span.chord.root, span.chord.tones, played.progression.scale)
        val goals = keys.map { (it + lift).coerceIn(lowest, highest) }
        val options = keys.zip(goals) { key, goal ->
            (goal - SEMITONES_PER_OCTAVE..goal + SEMITONES_PER_OCTAVE).filter {
                it in lowest..highest &&
                    if (key in from) to.intervalOf(it) in wanted.ifEmpty { to.intervals } else it % SEMITONES_PER_OCTAVE in scale
            }
        }
        return cheapestPath(options) { index, path, key ->
            val below = path?.key ?: span.chord.bass
            abs(key - goals[index]) +
                (if (path == null || path.key < key) 0.0 else if (path.key == key) CROWDED_COST else CROSSED_COST) +
                (if (isChords && below < key && isMuddy(below, key)) CROWDED_COST else 0.0) +
                (if (isChords && index == keys.lastIndex) to.missingCost(wanted, path, key) else 0.0)
        }
    }
}

private fun MelodyNote.soundsIn(ticks: IntRange): Boolean = startTick <= ticks.last && endTick > ticks.first

private fun MelodyNote.cutTo(start: Int, end: Int): MelodyNote? =
    if (start == startTick && end == endTick) this else between(start, end)

/** 두 건반이 한 건반으로 모이면 앞 음을 뒤 음이 시작할 때 끊는다. 다른 음에 덮인 음은 화면에 보이지 않은 채 소리만 난다. */
internal fun List<MelodyNote>.withoutCovered(): List<MelodyNote> = merged().groupBy { it.midi }.values.flatMap { notes ->
    val inOrder = notes.sortedBy { it.startTick }
    inOrder.zip(inOrder.drop(1).map { it.startTick } + Int.MAX_VALUE) { note, next ->
        if (note.endTick <= next) note else note.between(note.startTick, next - RELEASE)
    }.filterNotNull()
}

/** [bass] 를 근음으로 본 화음. 지속저음은 화음에 없어도 함께 울리는 음이다. */
private fun chordOn(bass: Int, tones: Set<Int>): ChordTones {
    val root = bass % SEMITONES_PER_OCTAVE
    return ChordTones(root, tones.map { (it - root).mod(SEMITONES_PER_OCTAVE) }.toSet() + 0)
}

/** [from] 에서 [keys] 만 누르던 것을 이 화음으로 옮기면 울릴 음정. 덜어 낸 구실은 여기서도 빼고, 새로 생긴 구실은 3도를 덜어 내지 않았을 때만 넣는다. */
private fun ChordTones.intervalsLike(from: ChordTones, keys: List<Int>): Set<Int> {
    val had = from.intervals.map(from::degreeOf).toSet()
    val used = keys.filter { it in from }.map { from.degreeOf(from.intervalOf(it)) }.toSet()
    val isBare = THIRD in had - used
    return intervals.filter { interval -> degreeOf(interval).let { it in used || (it !in had && !isBare) } }.toSet()
}

private const val THIRD = 1

/** 근음과 3도, 5도, 7도가 차례로 0 부터다. 얹은 음은 저마다 음수로 가린다. */
private fun ChordTones.degreeOf(interval: Int): Int = listOf(0, third, fifth, seventh).indexOf(interval).takeIf { it >= 0 } ?: -interval

/** 근음은 베이스가 짚고 5도는 없어도 같은 화음으로 들린다. */
private fun ChordTones.missingCost(wanted: Set<Int>, path: KeyPath?, key: Int): Double {
    val heard = generateSequence(path) { it.previous }.map { intervalOf(it.key) }.toSet() + intervalOf(key)
    return (wanted - heard).sumOf { if (it == 0 || it == fifth) MISSING_FRAME_COST else MISSING_COST }
}
