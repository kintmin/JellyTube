package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord

/**
 * 만들던 악보에서 화음을 붙일 자리. 베이스는 [bassLayerIndex] 번, 함께 얹은 가락은 [tuneLayerIndex] 번, 나머지는 [layerIndex] 번
 * 레이어에 이어 붙이고, null 이면 이어 붙일 레이어가 없는 것이다. [preceding] 은 바로 앞 마디까지 이어진 화음이고, 붙여 둔
 * 것이면 [precedingSong] 이 그 곡이다. 붙인 화음을 다시 연 자리면 [section] 이 그것이고, 그 음표는 [score] 에서 들어내 두었다.
 * [edits] 는 그 가운데 손으로 고친 것이다.
 */
data class ChordPlacement(
    val score: MelodyScore,
    val layerIndex: Int?,
    val bassLayerIndex: Int? = null,
    val tuneLayerIndex: Int? = null,
    val startTick: Int,
    val preceding: List<Chord> = emptyList(),
    val precedingSong: ChordSample.Varied? = null,
    val section: ChordSection? = null,
    val edits: Map<ChordRole, List<EditedNotes>> = emptyMap(),
) {

    val instrument: MelodyInstrument? get() = layerIndex?.let(::layerAt)?.instrument

    val bassInstrument: MelodyInstrument? get() = bassLayerIndex?.let(::layerAt)?.instrument

    val tuneLayer: MelodyNoteLayer? get() = tuneLayerIndex?.let(::layerAt)

    /** 베이스와 나머지를 모두 붙이려면 레이어가 몇 개까지 늘어나는가. */
    val layerCountAfter: Int get() = score.layers.size + listOf(layerIndex, bassLayerIndex).count { it == null }

    private fun layerAt(index: Int) = score.layers[index] as MelodyNoteLayer
}
