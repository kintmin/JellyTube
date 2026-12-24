package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.PitchName

/** 한 마디를 [bar] 틱으로 세어, [tick] 바로 앞 마디까지 끊기지 않고 알아들은 화음을 울린 순서로. 되풀이한 화음은 하나로 친다. */
internal fun MelodyNoteLayer.chordsBefore(tick: Int, bar: Int): List<Chord> = (0 until tick step bar)
    .runningFold(HeardBar(keys = emptyList(), chord = null)) { previous, start -> barAt(start, start + bar, previous) }
    .takeLastWhile { it.chord != null }
    .mapNotNull { it.chord }
    .fold(emptyList()) { chords, chord -> if (chords.lastOrNull()?.isEnharmonicWith(chord) == true) chords else chords + chord }

/** 한 마디에 울린 건반을 낮은 것부터 담은 [keys] 와 거기서 알아들은 [chord]. 모르면 null 이다. */
private class HeardBar(val keys: List<Int>, val chord: Chord?)

private fun MelodyNoteLayer.barAt(start: Int, end: Int, previous: HeardBar): HeardBar {
    val heard = notes.filter { it.startTick < end && it.endTick > start }
    val keys = heard.map { it.midi }.distinct().sorted()
    if (keys.isEmpty()) return HeardBar(keys, chord = null)
    val read = if (heard.isChordIn(start, end)) chordOf(keys) else null
    // 새 건반이 없으면 앞 화음이 이어지는 것이고, 베이스가 앞 마디에만 있으면 이 마디의 음으로는 근음을 알 수 없다.
    val continued = previous.chord.takeIf { previous.keys.containsAll(keys) }
    val hasLostBass = previous.keys.containsAll(keys) && previous.keys.first() !in keys
    return HeardBar(keys, chord = if (hasLostBass) continued else read ?: continued)
}

/**
 * 세 음이 함께 울리면 화음이고, 그보다 성기면 가온다 아래의 맨 아래 음에서 시작해 나눠 치는 것만 화음이다. 멜로디는 그런 일이
 * 드물다. 한 음씩 펼친 것은 8분음표만큼 촘촘해야 한다.
 */
private fun List<MelodyNote>.isChordIn(start: Int, end: Int): Boolean {
    val mostAtOnce = maxOf { note -> count { it.startTick <= note.startTick && it.endTick > note.startTick } }
    val bass = minOf { it.midi }
    val startsFromBass = bass < MIDDLE_C && any { it.startTick <= start && it.midi == bass }
    return mostAtOnce >= 3 || (startsFromBass && (mostAtOnce == 2 || size >= (end - start) / EIGHTH))
}

/** 울린 음이 화음의 음과 남김없이 같을 때만 그 화음으로 읽고, 근음은 맨 아래 음부터 찾는다. */
private fun chordOf(keys: List<Int>): Chord? = keys.map { it % SEMITONES_PER_OCTAVE }.distinct().firstNotNullOfOrNull { root ->
    val pitchClasses = keys.map { (it - root).mod(SEMITONES_PER_OCTAVE) }.toSet()
    val kinds = ChordKind.entries.filter { it.pitchClasses == pitchClasses }
    // 음이 같아도 모아 친 클러스터와 벌려 친 화음은 느낌이 다르다.
    val shaped = kinds.filter { kind -> keys.any { key -> kind.voicing.all { key + it.semitones in keys } } }
    (shaped.maxByOrNull { it.voicing.size } ?: kinds.firstOrNull())?.let { Chord(PitchName.COMMON[root], it).simplest }
}
