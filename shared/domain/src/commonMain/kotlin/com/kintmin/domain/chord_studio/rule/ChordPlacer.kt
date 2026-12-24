package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.PlacedChords
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.math.abs

/** 팝 멜로디(POP909)를 16음씩 자르면 95% 가 이만큼은 온음 안에서 움직이고, 흔한 화음을 한 음씩 펼친 것은 거의 모두 0.3 아래다. */
private const val MELODY_STEP_SHARE = 0.4

/**
 * [positionMs] 가 든 마디의 처음. 연 레이어나 앞 화음이 있는 레이어가 소리가 나고 그 마디에 비어 있으면 거기 이어 붙이고, 화음의
 * 베이스와 함께 얹은 가락은 저마다 베이스를 치던 레이어와 가장 높은 데서 멜로디를 부르던 레이어 가운데 그런 것에 이어 붙인다.
 */
fun chordPlacementAt(score: MelodyScore, positionMs: Long, openedLayerIndex: Int?): ChordPlacement {
    val bar = score.ticksPerBar
    // 마디 선의 시각은 밀리초 아래를 버린 값이라, 그만큼 더하지 않으면 앞 마디로 읽힌다.
    val startTick = score.tickAt(positionMs + 1) / bar * bar
    val layers = score.pitchedLayers
    val chordsByLayer = score.chordsBefore(startTick)
    val chordLayerIndex = openedLayerIndex.takeIf { it in chordsByLayer } ?: chordsByLayer.maxByOrNull { it.value.size }?.key
    val section = score.sectionsSoundingBefore(startTick).lastOrNull { it.layerIndexOf(ChordRole.CHORDS) == chordLayerIndex }
    val openLayers = layers.filterValues { it.isEmptyBetween(startTick, startTick + bar) }
    val basses = layers.filterValues { it.instrument == MelodyInstrument.BASS }.keys
    // 앞서 얹은 가락은 많이 뛰어다녀도 가락이다.
    val sungLayerIndex = section?.layerIndexOf(ChordRole.TUNE)
    val melodies = openLayers.filter { (index, layer) ->
        index == sungLayerIndex || (index !in basses && index !in chordsByLayer && layer.isMelody)
    }
    val layerIndex = listOfNotNull(openedLayerIndex.takeUnless { it in melodies }, chordLayerIndex, openedLayerIndex)
        .firstOrNull { it in openLayers && (it !in basses || it == chordLayerIndex) }
    return ChordPlacement(
        score = score,
        layerIndex = layerIndex,
        bassLayerIndex = (listOfNotNull(openedLayerIndex, section?.layerIndexOf(ChordRole.BASS)) + basses)
            .firstOrNull { it in basses && it in openLayers && it != layerIndex },
        tuneLayerIndex = sungLayerIndex?.takeIf { it in openLayers }
            ?: melodies.maxByOrNull { (_, layer) -> layer.notes.map { it.midi }.average() }?.key,
        startTick = startTick,
        preceding = chordsByLayer[chordLayerIndex].orEmpty(),
    )
}

/** 화음이 울릴 마디가 모두 비어 있으면 이어 붙일 레이어에, 아니면 새 레이어에 붙인다. */
fun ChordPlacement.place(chords: ChordPerformance): PlacedChords {
    val song = inMeterFor(chords)
    val bar = song.ticksPerBar
    val from = startTick / score.ticksPerBar * bar
    val played = chords.score.layers.filterIsInstance<MelodyNoteLayer>()
    val endTick = from + (played.maxOf { layer -> layer.notes.maxOf { it.endTick } } + bar - 1) / bar * bar
    val layers = song.layers.toMutableList()
    val section = chords.score.chordSections.single()
    val hasTune = section.parts.any { it.role == ChordRole.TUNE }
    val placedIndices = section.parts.zip(played) { part, layer ->
        val index = when (part.role) {
            // 멜로디를 부르던 레이어를 열어 두었으면 그 자리는 가락에 내준다.
            ChordRole.CHORDS -> layerIndex.takeUnless { hasTune && it == tuneLayerIndex }
            ChordRole.BASS -> bassLayerIndex
            ChordRole.TUNE -> tuneLayerIndex
        }
        val added = layer.notes.map { it.copy(startTick = it.startTick + from) }
        val existing = index?.let { layers[it] as MelodyNoteLayer }?.takeIf { it.isEmptyBetween(from, endTick) }
        if (existing == null) {
            layers += layer.copy(notes = added)
            layers.lastIndex to added.indices
        } else {
            // 빈 레이어의 크기는 멜로디 한 줄에 맞춘 것이라, 화음을 그대로 넣으면 멜로디를 덮는다.
            val volume = if (existing.notes.isEmpty()) layer.volume else existing.volume
            layers[index] = existing.copy(notes = existing.notes + added, volume = volume)
            index to (existing.notes.size until existing.notes.size + added.size)
        }
    }
    val placedSection = section.copy(
        parts = section.parts.zip(placedIndices) { part, (index, _) -> part.copy(layerIndex = index, startTick = from) },
    )
    val (placedIndex, noteIndices) = placedIndices.first()
    return PlacedChords(
        performance = ChordPerformance(
            score = song.copy(layers = layers, chordSections = song.chordSections + placedSection),
            cues = chords.cues.map { it.copy(startTick = it.startTick + from) },
        ),
        layerIndex = placedIndex,
        noteIndices = noteIndices,
        endTick = endTick,
    )
}

/** [pattern] 으로 치면 화음이 곡의 마디에 맞춰 바뀌는가. */
fun ChordPlacement.fits(pattern: ChordPattern): Boolean {
    val chords = tryOut(pattern)
    val bar = inMeterFor(chords).ticksPerBar
    return chords.cues.zipWithNext { cue, next -> next.startTick - cue.startTick }.all { it % bar == 0 || bar % it == 0 }
}

/** 아직 아무 소리도 없는 곡은 붙이는 화음의 박자를 따른다. */
private fun ChordPlacement.inMeterFor(chords: ChordPerformance): MelodyScore =
    if (score.layers.any { it.hasSound }) score else score.copy(beatsPerBar = chords.score.beatsPerBar)

/** 한 음씩 부르고 걸어 다니는 레이어. 화음을 한 음씩 펼쳐 치는 레이어는 건너뛰어 다닌다. */
private val MelodyNoteLayer.isMelody: Boolean
    get() {
        val moves = notes.sortedBy { it.startTick }.zipWithNext()
        return notes.isNotEmpty() && moves.all { (note, next) -> note.endTick <= next.startTick } &&
            moves.count { (note, next) -> abs(next.midi - note.midi) <= 2 } >= moves.size * MELODY_STEP_SHARE
    }

private fun MelodyNoteLayer.isEmptyBetween(startTick: Int, endTick: Int): Boolean =
    notes.none { it.startTick < endTick && it.endTick > startTick }
