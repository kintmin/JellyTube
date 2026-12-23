package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord

/**
 * 만들던 악보에서 화음을 붙일 자리. [layerIndex] 가 null 이면 이어 붙일 레이어가 없는 것이다. [preceding] 은 바로 앞 마디까지
 * 이어진 화음이다.
 */
data class ChordPlacement(
    val score: MelodyScore,
    val layerIndex: Int?,
    val startTick: Int,
    val preceding: List<Chord> = emptyList(),
) {

    val instrument: MelodyInstrument? get() = layerIndex?.let { (score.layers[it] as MelodyNoteLayer).instrument }
}
