package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval.Companion.UNISON
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.PitchName

/**
 * 레이어마다 [tick] 바로 앞 마디까지 끊기지 않고 이어진 화음을 울린 순서로. 붙인 화음은 담아 둔 흐름에서, 직접 찍은 것은 음표에서
 * 읽는다. 붙인 화음을 치던 레이어를 지웠으면 null 번에 담는다.
 */
internal fun MelodyScore.chordsBefore(tick: Int): Map<Int?, List<Chord>> = buildMap {
    val sections = sectionsSoundingBefore(tick)
    putAll(heardChordsBefore(tick) - sections.flatMap { section -> section.parts.mapNotNull { it.layerIndex } }.toSet())
    sections.forEach { put(it.layerIndexOf(ChordRole.CHORDS), it.chordsBefore(tick)) }
}

/** 이 흐름만 있는 곡에서 다시 연 자리. */
internal val ChordSection.alone: ChordPlacement
    get() = ChordPlacement(MelodyScore(beatsPerBar = setting.beatsPerBar), layerIndex = null, startTick = 0, section = this)

/** 흐름의 화음마다 울리는 화음. 화음을 바꾸는 변주를 붙였으면 흐름에 적힌 것과 다르고, 이름이 없는 화음은 null 이다. */
fun ChordSection.soundingChords(): List<Chord?> {
    val chords = song.progression.chords
    if (song.variation.change == null) return chords
    // 넘어가느라 끼운 화음은 그 화음보다 앞에 있어, 같은 화음의 것 가운데 마지막이 그 화음이다.
    val changed = voicedProgressionOf(song, alone).playedBy(song.variation).progression.chords.associateBy { it.source.link }
    return chords.mapIndexed { link, chord ->
        val voices = changed.getValue(link)
        when (voices.tones) {
            chord.pitchClasses -> chord
            voices.pitchClasses -> chordOf(voices.keys.all)
            // 보이싱이 덜어 낸 음도 그 화음의 음이다.
            else -> chordOf(voices.tones.map { it.inOctaveFrom(voices.root) }.sorted())?.withBass(voices.bass)
        }
    }
}

private fun Chord.withBass(key: Int): Chord =
    copy(bassInterval = kind.bassIntervals.find { (root.pitchClass + it.semitones - key).mod(SEMITONES_PER_OCTAVE) == 0 } ?: UNISON)

/** [tick] 바로 앞 마디에서 소리가 나는 구간을 시작한 순서로. */
internal fun MelodyScore.sectionsSoundingBefore(tick: Int): List<ChordSection> {
    val audible = pitchedLayers.keys
    return chordSections
        .filter { section ->
            section.startTick < tick && section.endTick > tick - ticksPerBar && section.parts.any { it.layerIndex in audible }
        }
        .sortedBy { it.startTick }
}

/** [tick] 바로 앞 마디까지 끊기지 않고 이어 붙인 구간을 시작한 순서로. */
internal fun MelodyScore.sectionsLeadingTo(tick: Int): List<ChordSection> =
    generateSequence(sectionsSoundingBefore(tick)) { sectionsSoundingBefore(it.first().startTick) }
        .takeWhile { it.isNotEmpty() }
        .flatten()
        .sortedBy { it.startTick }
        .toList()

/** 거꾸로 치거나 되풀이하는 방식도 있어, 마지막으로 울린 순서로 세운다. */
private fun ChordSection.chordsBefore(tick: Int): List<Chord> {
    val sounded = cues.filter { startTick + it.startTick < tick }.map { it.chordIndex }
    return song.progression.preceding + sounded.asReversed().distinct().asReversed().map(song.progression.chords::get)
}

/** 되풀이한 화음은 하나로 친다. */
private fun MelodyScore.heardChordsBefore(tick: Int): Map<Int, List<Chord>> {
    val (basses, others) = pitchedLayers.toList().partition { (_, layer) -> layer.instrument == MelodyInstrument.BASS }
    fun List<Pair<Int, MelodyNoteLayer>>.read() = associate { (index, layer) ->
        index to layer.chordsBefore(tick, ticksPerBar, basses.filter { it.first != index }.flatMap { it.second.notes })
    }.filterValues { it.isNotEmpty() }
    // 근음과 5도를 오가는 베이스 줄도 파워 코드로 읽히므로, 화음을 치는 레이어가 따로 없을 때만 읽는다.
    return others.read().ifEmpty { basses.read() }
}

private fun MelodyNoteLayer.chordsBefore(tick: Int, bar: Int, bassNotes: List<MelodyNote>): List<Chord> = (0 until tick step bar)
    .runningFold(HeardBar(keys = emptyList(), chord = null)) { previous, start -> barAt(start, start + bar, bassNotes, previous) }
    .takeLastWhile { it.chord != null }
    .mapNotNull { it.chord }
    .fold(emptyList()) { chords, chord -> if (chords.lastOrNull()?.isEnharmonicWith(chord) == true) chords else chords + chord }

/** 한 마디에 울린 건반을 낮은 것부터 담은 [keys] 와 거기서 알아들은 [chord]. 모르면 null 이다. */
private class HeardBar(val keys: List<Int>, val chord: Chord?)

/** 베이스를 따로 치면 그 마디에서 처음 짚은 음만 본다. 뒤에 오는 음은 다음 화음으로 걸어가는 것일 수 있다. */
private fun MelodyNoteLayer.barAt(start: Int, end: Int, bassNotes: List<MelodyNote>, previous: HeardBar): HeardBar {
    val heard = notes.soundingIn(start, end)
    if (heard.isEmpty()) return HeardBar(keys = emptyList(), chord = null)
    val bass = bassNotes.soundingIn(start, end).minWithOrNull(compareBy({ it.startTick }, { it.midi }))
        ?.takeIf { bass -> heard.all { it.midi > bass.midi } }
    val keys = (heard + listOfNotNull(bass)).map { it.midi }.distinct().sorted()
    val read = if (heard.isChordIn(start, end, bass)) chordOf(keys) else null
    // 새 건반이 없으면 앞 화음이 이어지는 것이고, 베이스가 앞 마디에만 있으면 이 마디의 음으로는 근음을 알 수 없다.
    val continued = previous.chord.takeIf { previous.keys.containsAll(keys) }
    val hasLostBass = previous.keys.containsAll(keys) && previous.keys.first() !in keys
    return HeardBar(keys, chord = if (hasLostBass) continued else read ?: continued)
}

private fun List<MelodyNote>.soundingIn(start: Int, end: Int): List<MelodyNote> = filter { it.startTick < end && it.endTick > start }

/**
 * 세 음이 함께 울리면 화음이고, 그보다 성기면 마디의 처음에 베이스를 딛고 나눠 치는 것만 화음이다. 베이스는 따로 치는 [bass] 거나
 * 가온다 아래의 맨 아래 음이다. 한 음씩 펼친 것은 8분음표만큼 촘촘해야 한다.
 */
private fun List<MelodyNote>.isChordIn(start: Int, end: Int, bass: MelodyNote?): Boolean {
    val mostAtOnce = maxOf { note -> count { it.startTick <= note.startTick && it.endTick > note.startTick } }
    val lowest = bass?.midi ?: minOf { it.midi }
    val startsFromBass = lowest < MIDDLE_C && (this + listOfNotNull(bass)).any { it.startTick <= start && it.midi == lowest }
    // 베이스가 따로 있으면 멜로디도 그 위에서 촘촘히 움직인다. 펼친 화음은 첫 박을 베이스에 맡기지만 멜로디는 대개 첫 박부터 부른다.
    val eighths = (end - start) / EIGHTH
    val isSpread = if (bass == null) size >= eighths else size + 1 >= eighths && none { it.startTick <= start }
    return mostAtOnce >= 3 || (startsFromBass && (mostAtOnce == 2 || isSpread))
}

/** 울린 음이 화음의 음과 남김없이 같을 때만 그 화음으로 읽고, 근음은 맨 아래 음부터 찾는다. */
private fun chordOf(keys: List<Int>): Chord? = keys.map { it % SEMITONES_PER_OCTAVE }.distinct().firstNotNullOfOrNull { root ->
    val pitchClasses = keys.map { (it - root).mod(SEMITONES_PER_OCTAVE) }.toSet()
    val kinds = ChordKind.entries.filter { it.pitchClasses == pitchClasses }
    // 음이 같아도 모아 친 클러스터와 벌려 친 화음은 느낌이 다르다.
    val shaped = kinds.filter { it.hasShapeIn(keys) }
    (shaped.maxByOrNull { it.voicing.size } ?: kinds.firstOrNull())?.let { Chord(PitchName.COMMON[root], it).simplest }
}
