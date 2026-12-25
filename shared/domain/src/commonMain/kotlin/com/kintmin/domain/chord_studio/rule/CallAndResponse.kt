package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

/** 받아서 되풀이할 토막에서 가장 많은 음의 수와, 첫 음에서 끝 음까지 가장 긴 사이. 더 길면 대답이 아니라 따라 부르는 것으로 들린다. */
private const val MOTIF_NOTES = 4
private const val MOTIF_TICKS = 3 * BEAT

/** 반음 하나를 1 로 잰 비용. 부딪치느니 토막과 다르게 오르내리는 편이 낫다. */
private const val BACKWARD_COST = 12
private const val CLASH_COST = 24

/** 멜로디를 알기 전의 모양. 대답은 [answering] 이 채운다. */
internal fun VoicedProgression.callAndResponse() = eachChord { chord ->
    playBass(0, bar, chord.bass, NORMAL)
    play(0, bar, chord.upper, SOFT)
}

/** 멜로디가 쉬는 자리마다 방금 부른 토막을 낮은 데서 받아 대답하고, 그동안 화음은 비켜 있는다. 멜로디가 없으면 스스로 묻는다. */
internal fun PlayedChords.answering(): Phrase {
    val heard = melody.filter { it.startTick in 0 until phrase.endTick }
    val calls = if (heard.isEmpty()) ownCalls() else emptyList()
    val answers = answersTo((heard + calls).topLine())
    val held = spans.flatMap { span ->
        val keys = if (heard.isEmpty()) span.chord.inner else span.chord.upper
        span.ticks.without(answers).flatMap { free ->
            NoteWriter(free.first).apply { play(0, free.last + 1 - free.first, keys, SOFT) }.upper
        }
    }
    return Phrase(phrase.bass, (held + calls + answers.flatten()).merged(), phrase.chords, phrase.endTick)
}

/** 칸마다 속소리 위에서 두 박 동안 묻는다. 한 칸을 둘이 나눠 쓰면 뒤 화음은 대답할 자리다. */
private fun PlayedChords.ownCalls(): List<MelodyNote> = phrase.chords.filterNot { it.chord.source.isLater }.flatMap { cue ->
    val (low, middle, high) = cue.chord.melodyLadder(3)
    NoteWriter(cue.startTick).apply {
        play(0, EIGHTH, middle, STRONG)
        play(EIGHTH, EIGHTH, high, NORMAL)
        play(BEAT, BEAT, low, NORMAL)
    }.upper
}

private fun List<MelodyNote>.topLine(): List<MelodyNote> =
    groupBy { it.startTick }.values.map { same -> same.maxBy { it.midi } }.sortedBy { it.startTick }

/** [line] 이 한 박 넘게 새 음을 내지 않는 자리마다 하나씩. */
private fun PlayedChords.answersTo(line: List<MelodyNote>): List<List<MelodyNote>> {
    val nextStarts = line.drop(1).map { it.startTick } + phrase.endTick
    return line.indices.map { index ->
        val from = line[index].startTick + BEAT
        val until = nextStarts[index]
        val sung = line.take(index + 1).takeLast(MOTIF_NOTES)
        val motifs = sung.filter { line[index].startTick - it.startTick <= MOTIF_TICKS }.let { near -> near.indices.map(near::drop) }
        lowered(motifs.firstNotNullOfOrNull { it.movedInto(from, until) } ?: sung.takeLast(2).echoedIn(from, until), under = line[index])
    }.filter { it.isNotEmpty() }
}

/** 박에서의 자리를 지킨 채 [from] 뒤로 옮긴다. [until] 까지 다 부를 수 없으면 null 이다. */
private fun List<MelodyNote>.movedInto(from: Int, until: Int): List<MelodyNote>? {
    val shift = (from - first().startTick).upToBeat()
    if (size < 2 || last().startTick + shift + EIGHTH > until) return null
    return map { it.copy(startTick = it.startTick + shift, lengthTick = minOf(it.lengthTick, until - RELEASE - it.startTick - shift)) }
}

/** 받을 토막이 쉬는 자리보다 길면 마지막 두 음만 짧고 길게 메아리친다. */
private fun List<MelodyNote>.echoedIn(from: Int, until: Int): List<MelodyNote> {
    val start = from.upToBeat()
    if (until - start < BEAT) return emptyList()
    return NoteWriter(start).apply {
        play(0, EIGHTH, this@echoedIn.first().midi, NORMAL)
        play(EIGHTH, minOf(until - start - EIGHTH, BEAT), this@echoedIn.last().midi, NORMAL)
    }.upper
}

private fun Int.upToBeat(): Int = (this + BEAT - 1) / BEAT * BEAT

/** [motif] 의 오르내림을 멜로디 아래로 내려, 그때 울리는 화음의 음과 음계로 옮긴다. 아직 끌고 있는 [under] 와는 반음으로 부딪치지 않는다. */
private fun PlayedChords.lowered(motif: List<MelodyNote>, under: MelodyNote): List<MelodyNote> {
    if (motif.isEmpty()) return emptyList()
    val ceiling = progression.voicer.ceiling
    // 올라갈 수 있는 끝에서 5도 아래를 가운데로 삼으면 오르내릴 자리가 위아래로 남는다.
    val average = motif.map { it.midi }.average()
    val drop = (1..3).map { it * SEMITONES_PER_OCTAVE }.minBy { abs(average - it - (ceiling - 7)) }
    return motif.fold(emptyList()) { answer, note ->
        val span = spans.last { it.ticks.first <= note.startTick }
        val sounding = note.between(note.startTick, minOf(note.endTick, span.ticks.last + 1 - RELEASE)) ?: return@fold answer
        val before = answer.lastOrNull()?.midi
        val chord = span.chord
        val isEdge = before == null || note === motif.last()
        val tones = if (isEdge) chord.tones else scaleOver(chord.root, chord.tones, progression.scale)
        val goal = note.midi - drop
        val key = (LOWEST_KEY + SEMITONES_PER_OCTAVE..ceiling).filter { it % SEMITONES_PER_OCTAVE in tones && it != before }.minBy { key ->
            val isBackward = before != null && (key - before) * (goal - before) < 0
            val isClashing = under.endTick > note.startTick && (under.midi - key).mod(SEMITONES_PER_OCTAVE) in listOf(1, 11)
            abs(key - goal) + (if (isBackward) BACKWARD_COST else 0) + (if (isClashing) CLASH_COST else 0)
        }
        answer + sounding.copy(midi = key, velocity = if (before == null) STRONG else NORMAL, cents = 0)
    }
}

/** 차례로 이어지는 [answers] 를 비우고 남은, 한 박이 넘는 토막들. */
private fun IntRange.without(answers: List<List<MelodyNote>>): List<IntRange> {
    val busy = answers.map { it.first().startTick until it.last().endTick + RELEASE }.filter { it.first <= last && it.last >= first }
    return (listOf(first) + busy.map { it.last + 1 }).zip(busy.map { it.first } + (last + 1)) { start, end -> start until end }
        .filter { it.last + 1 - it.first >= BEAT }
}
