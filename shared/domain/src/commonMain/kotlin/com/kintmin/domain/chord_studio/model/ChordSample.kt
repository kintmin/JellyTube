package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind

sealed interface ChordSample {

    data class Single(val kind: ChordKind) : ChordSample

    data class Connected(val connection: ChordConnection) : ChordSample

    /** [progression] 의 [from] 번째 화음부터 끝까지. 앞을 잘라 담지 않아야 울리는 높이가 처음부터 들을 때와 같다. */
    data class Linked(val progression: ChordProgression, val from: Int = 0) : ChordSample
}
