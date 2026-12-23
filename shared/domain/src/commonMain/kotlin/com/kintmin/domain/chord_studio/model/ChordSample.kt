package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter

sealed interface ChordSample {

    /** 차례로 울리는 화음들. 화음마다 낮은 음부터 담는다. */
    val chords: List<List<Pitch>>

    /** 들리는 차이가 화음에서만 나오도록 모두 도에서 시작한다. */
    data class Single(val kind: ChordKind) : ChordSample {
        override val chords: List<List<Pitch>>
            get() = listOf(kind.pitchesFrom(Pitch(PitchLetter.C, octave = if (kind in LOW_KINDS) 3 else 4)))
    }

    data class Connected(val connection: ChordConnection) : ChordSample {
        override val chords: List<List<Pitch>> get() = connection.example
    }

    private companion object {
        /** 넓게 벌리거나 묵직해야 하는 화음. 한 옥타브 낮게 친다. */
        val LOW_KINDS = setOf(
            ChordKind.DOMINANT_7_FLAT_9,
            ChordKind.DOMINANT_7_SHARP_9,
            ChordKind.DOMINANT_9_SHARP_11,
            ChordKind.DOMINANT_13,
            ChordKind.DOMINANT_7_FLAT_13,
            ChordKind.QUINTAL,
            ChordKind.POWER,
            ChordKind.TRITONE_POWER,
            ChordKind.SPREAD_CLUSTER,
            ChordKind.POLYCHORD,
            ChordKind.ELEKTRA,
            ChordKind.AUGURS,
            ChordKind.MYSTIC,
            ChordKind.FARBEN,
            ChordKind.OVERTONE,
        )
    }
}
