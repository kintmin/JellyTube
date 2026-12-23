package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.PlacedChords
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodyScore.Companion.TICKS_PER_BAR

/** [positionMs] 가 든 마디의 처음. 연 레이어나 앞 화음이 있는 레이어가 소리가 나고 그 마디에 비어 있으면 거기 이어 붙인다. */
fun chordPlacementAt(score: MelodyScore, positionMs: Long, openedLayerIndex: Int?): ChordPlacement {
    // 마디 선의 시각은 밀리초 아래를 버린 값이라, 그만큼 더하지 않으면 앞 마디로 읽힌다.
    val startTick = score.tickAt(positionMs + 1) / TICKS_PER_BAR * TICKS_PER_BAR
    val layers = score.pitchedLayers
    val chordsByLayer = layers.mapValues { (_, layer) -> layer.chordsBefore(startTick) }.filterValues { it.isNotEmpty() }
    val chordLayerIndex = openedLayerIndex.takeIf { it in chordsByLayer } ?: chordsByLayer.maxByOrNull { it.value.size }?.key
    return ChordPlacement(
        score = score,
        layerIndex = listOfNotNull(openedLayerIndex, chordLayerIndex)
            .firstOrNull { layers[it]?.isEmptyBetween(startTick, startTick + TICKS_PER_BAR) == true },
        startTick = startTick,
        preceding = chordsByLayer[chordLayerIndex].orEmpty(),
    )
}

/** 화음이 울릴 마디가 모두 비어 있으면 이어 붙일 레이어에, 아니면 새 레이어에 붙인다. */
fun ChordPlacement.place(chords: ChordPerformance): PlacedChords {
    val played = chords.score.layers.single() as MelodyNoteLayer
    val added = played.notes.map { it.copy(startTick = it.startTick + startTick) }
    val endTick = (added.maxOf { it.endTick } + TICKS_PER_BAR - 1) / TICKS_PER_BAR * TICKS_PER_BAR
    val placedIndex = layerIndex?.takeIf { (score.layers[it] as MelodyNoteLayer).isEmptyBetween(startTick, endTick) } ?: score.layers.size
    val layer = score.layers.getOrNull(placedIndex) as MelodyNoteLayer? ?: MelodyNoteLayer(played.instrument)
    val placedLayer = layer.copy(notes = layer.notes + added)
    return PlacedChords(
        performance = ChordPerformance(
            score = score.copy(layers = score.layers.take(placedIndex) + placedLayer + score.layers.drop(placedIndex + 1)),
            cues = chords.cues.map { it.copy(startTick = it.startTick + startTick) },
        ),
        layerIndex = placedIndex,
        noteIndices = layer.notes.size until placedLayer.notes.size,
        endTick = endTick,
    )
}

private fun MelodyNoteLayer.isEmptyBetween(startTick: Int, endTick: Int): Boolean =
    notes.none { it.startTick < endTick && it.endTick > startTick }
