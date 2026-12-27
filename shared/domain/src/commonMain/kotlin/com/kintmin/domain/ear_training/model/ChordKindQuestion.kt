package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.ChordKind

data class ChordKindQuestion(val rootMidi: Int, val answer: ChordKind) {

    /** 같은 근음에서 [kind] 를 쌓은 음. */
    fun midisOf(kind: ChordKind): List<Int> = kind.voicing.map { rootMidi + it.semitones }
}
