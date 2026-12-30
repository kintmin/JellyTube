package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote

/** 두 화음이 나눠 쓰는 한 칸. [middle] 부터 [later] 가 울린다. */
private class SharedSlot(val startTick: Int, val middle: Int, val endTick: Int, val later: ChordVoices)

/**
 * 치는 방식은 저마다 칸을 통째로 채운다. 그래서 두 화음이 나눠 쓰는 칸은 앞 화음으로만 친 것과 뒤 화음으로만 친 것을 가운데에서
 * 잇고, 반 칸뿐인 끝 화음은 울릴 때마다 가운데에서 그치게 한다. 거꾸로 치거나 되풀이하면 끝 화음 뒤에도 다른 화음이 온다.
 */
internal fun VoicedProgression.playSharing(play: VoicedProgression.() -> Phrase): Phrase {
    val phrase = playSpliced(play)
    val ends = phrase.chords.drop(1).map { it.startTick } + phrase.endTick
    return phrase.chords.zip(ends).filter { (cue, _) -> cue.chord.source.endsHalfway }
        .foldRight(phrase) { (cue, end), rest -> rest.without(cue.startTick + middleOf(end - cue.startTick), end) }
}

/** [from] 부터 [until] 까지 덜어 내고 뒤를 당긴 것. */
private fun Phrase.without(from: Int, until: Int): Phrase {
    fun pulled(tick: Int) = if (tick < until) tick else tick - (until - from)
    fun List<MelodyNote>.without() = mapNotNull { note ->
        val isUntouched = note.startTick >= until || note.endTick <= from
        if (isUntouched) note.copy(startTick = pulled(note.startTick)) else note.between(note.startTick, from - RELEASE)
    }
    return Phrase(bass.without(), upper.without(), chords.map { VoicedCue(pulled(it.startTick), it.chord) }, pulled(endTick), lead)
}

private fun VoicedProgression.playSpliced(play: VoicedProgression.() -> Phrase): Phrase {
    val (laters, firsts) = chords.partition { it.source.isLater }
    if (laters.isEmpty()) return play()
    val laterBySlot = laters.filterNot { it.source.isApproach }.associateBy { it.source.slot }

    // 어느 칸에서든 다음 칸으로 넘어가면 그 칸의 앞 화음부터 울린다.
    fun playWith(shared: (first: ChordVoices, later: ChordVoices) -> ChordVoices): Phrase = withChords(
        firsts.map { chord ->
            val later = laterBySlot[chord.source.slot].takeUnless { chord.source.isApproach }
            if (later == null) chord else shared(chord, later)
        },
        following = firsts,
    ).play()

    // 다음 화음으로 넘어가려고 끼운 것에 자리를 내주는 것은 뒤 화음이라, 길이는 그것을 따른다.
    val first = playWith { chord, later -> chord.lasting(later.length) }
    val second = playWith { _, later -> later }
    val slots = second.chords.zip(second.chords.drop(1).map { it.startTick } + second.endTick)
        .filter { (cue, _) -> cue.chord.source.isLater }
        .map { (cue, end) -> SharedSlot(cue.startTick, cue.startTick + middleOf(end - cue.startTick), end, cue.chord) }
    return Phrase(
        bass = slots.splice(first.bass, second.bass),
        upper = slots.splice(first.upper, second.upper),
        chords = (first.chords + slots.map { VoicedCue(it.middle, it.later) }).sortedBy { it.startTick },
        endTick = first.endTick,
        lead = first.lead,
    )
}

/** [length] 를 둘로 나누는 자리. 박과 어긋나면 다음 박으로 미룬다. */
private fun VoicedProgression.middleOf(length: Int): Int =
    (length / 2).let { half -> if (half < BEAT || isStrong(half)) half else (half + BEAT - 1) / BEAT * BEAT }

/** 가운데에 걸친 음은 앞에서 끊고 뒤 화음의 음으로 다시 친다. 거기서 새로 치는 음과 건반이 같으면 하나로 합친다. */
private fun List<SharedSlot>.splice(first: List<MelodyNote>, second: List<MelodyNote>): List<MelodyNote> {
    fun middleAt(tick: Int): Int? = firstOrNull { tick in it.startTick until it.endTick }?.middle
    val before = first.mapNotNull { note ->
        val middle = middleAt(note.startTick)
        if (middle == null || note.endTick <= middle) note else note.between(note.startTick, middle - RELEASE)
    }
    val after = second.mapNotNull { note ->
        val middle = middleAt(note.startTick) ?: return@mapNotNull null
        if (note.startTick >= middle) note else note.between(middle, note.endTick)
    }
    return (before + after).merged()
}

/** 같은 화음이 다음 칸까지 이어지면 다시 치지 않고 누르고 있는다. */
internal fun Phrase.sustained(): Phrase {
    val cues = chords.mapIndexed { index, cue ->
        if (cue.chord.continues(chords.getOrNull(index - 1)?.chord)) VoicedCue(cue.startTick, cue.chord, isHeld = true) else cue
    }
    val held = cues.filter { it.isHeld }.map { it.startTick }.toSet()
    if (held.isEmpty()) return this
    fun List<MelodyNote>.tied(): List<MelodyNote> = groupBy { it.midi }.values.flatMap { notes ->
        notes.sortedBy { it.startTick }.fold(emptyList<MelodyNote>()) { tied, note ->
            if (note.startTick in held) tied.dropLast(1) + tied.last().run { copy(lengthTick = note.endTick - startTick) } else tied + note
        }
    }.sortedWith(compareBy({ it.startTick }, { it.midi }))
    return Phrase(bass.tied(), upper.tied(), cues, endTick, lead)
}

private fun ChordVoices.continues(before: ChordVoices?): Boolean =
    before != null && source.link == before.source.link && !source.isApproach && !before.source.isApproach && keys.all == before.keys.all

/** 16분음표가 안 되게 남으면 잡음처럼 들려 치지 않는다. */
internal fun MelodyNote.between(start: Int, end: Int): MelodyNote? =
    if (end - start < SIXTEENTH - RELEASE) null else copy(startTick = start, lengthTick = end - start)
