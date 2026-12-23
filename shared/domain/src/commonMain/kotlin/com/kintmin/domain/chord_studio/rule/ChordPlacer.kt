package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.PlacedChords
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

/** [positionMs] 가 든 마디의 처음. 연 레이어나 앞 화음이 있는 레이어가 소리가 나고 그 마디에 비어 있으면 거기 이어 붙인다. */
fun chordPlacementAt(score: MelodyScore, positionMs: Long, openedLayerIndex: Int?): ChordPlacement {
    val bar = score.ticksPerBar
    // 마디 선의 시각은 밀리초 아래를 버린 값이라, 그만큼 더하지 않으면 앞 마디로 읽힌다.
    val startTick = score.tickAt(positionMs + 1) / bar * bar
    val layers = score.pitchedLayers
    val chordsByLayer = layers.mapValues { (_, layer) -> layer.chordsBefore(startTick, bar) }.filterValues { it.isNotEmpty() }
    val chordLayerIndex = openedLayerIndex.takeIf { it in chordsByLayer } ?: chordsByLayer.maxByOrNull { it.value.size }?.key
    return ChordPlacement(
        score = score,
        layerIndex = listOfNotNull(openedLayerIndex, chordLayerIndex)
            .firstOrNull { layers[it]?.isEmptyBetween(startTick, startTick + bar) == true },
        startTick = startTick,
        preceding = chordsByLayer[chordLayerIndex].orEmpty(),
    )
}

/** 화음이 울릴 마디가 모두 비어 있으면 이어 붙일 레이어에, 아니면 새 레이어에 붙인다. */
fun ChordPlacement.place(chords: ChordPerformance): PlacedChords {
    val song = inMeterFor(chords)
    val bar = song.ticksPerBar
    val from = startTick / score.ticksPerBar * bar
    val played = chords.score.layers.single() as MelodyNoteLayer
    val added = played.notes.map { it.copy(startTick = it.startTick + from) }
    val endTick = (added.maxOf { it.endTick } + bar - 1) / bar * bar
    val placedIndex = layerIndex?.takeIf { (song.layers[it] as MelodyNoteLayer).isEmptyBetween(from, endTick) } ?: song.layers.size
    val layer = song.layers.getOrNull(placedIndex) as MelodyNoteLayer? ?: MelodyNoteLayer(played.instrument)
    val placedLayer = layer.copy(notes = layer.notes + added)
    return PlacedChords(
        performance = ChordPerformance(
            score = song.copy(layers = song.layers.take(placedIndex) + placedLayer + song.layers.drop(placedIndex + 1)),
            cues = chords.cues.map { it.copy(startTick = it.startTick + from) },
        ),
        layerIndex = placedIndex,
        noteIndices = layer.notes.size until placedLayer.notes.size,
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

private fun MelodyNoteLayer.isEmptyBetween(startTick: Int, endTick: Int): Boolean =
    notes.none { it.startTick < endTick && it.endTick > startTick }
