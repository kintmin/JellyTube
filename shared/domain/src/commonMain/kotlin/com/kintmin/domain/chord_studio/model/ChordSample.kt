package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName

sealed interface ChordSample {

    /** 처음부터 끝까지 한 방식으로 치는 것. */
    sealed interface Passage : ChordSample

    /** 치는 방식이 들어 있지 않아 고른 리듬으로 치는 것. */
    sealed interface Plain : Passage

    data class Single(val chord: Chord) : Plain {

        constructor(kind: ChordKind) : this(Chord(PitchName(PitchLetter.C), kind))
    }

    data class Connected(val connection: ChordConnection) : Plain

    /** [progression] 의 [from] 번째 화음부터 끝까지. 앞을 잘라 담지 않아야 울리는 높이가 처음부터 들을 때와 같다. */
    data class Linked(val progression: ChordProgression, val from: Int = 0) : Plain

    /** [theme] 은 테마에서 시작한 것에만 있다. */
    data class Varied(
        val progression: ChordProgression,
        val variation: ChordVariation,
        val tune: Tune? = null,
        val theme: SongTheme? = null,
    ) : Passage

    /** 한 곡으로 펼친 것의 [from] 번째 구간부터 끝까지. */
    data class Arranged(val parts: List<SongPart>, val from: Int = 0) : ChordSample
}
