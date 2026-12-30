package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.musictheory.ChordKind

/** [feeling] 에 맞는 화음을 그것이 대표 느낌인 것부터 권한다. null 은 가리지 않는다는 뜻이다. */
fun recommendChords(feeling: ChordFeeling?): List<ChordKind> = ChordKind.entries
    .filter { feeling == null || feeling in it.impression.feelings }
    .sortedBy { it.impression.feelings.indexOf(feeling) }

/** 이 느낌을 처음 들려줄 때 쓰는 화음. */
val ChordFeeling.representative: ChordKind
    get() = when (this) {
        ChordFeeling.BRIGHT -> ChordKind.MAJOR
        ChordFeeling.COZY -> ChordKind.MINOR_7
        ChordFeeling.NOSTALGIC -> ChordKind.MAJOR_7
        ChordFeeling.SAD -> ChordKind.MINOR
        ChordFeeling.DREAMY -> ChordKind.PENTATONIC_CLUSTER
        ChordFeeling.COOL -> ChordKind.QUARTAL
        ChordFeeling.GRAND -> ChordKind.QUINTAL
        ChordFeeling.TENSE -> ChordKind.AUGMENTED
        ChordFeeling.SCARY -> ChordKind.SEMITONE_CLUSTER
        ChordFeeling.STRANGE -> ChordKind.PETRUSHKA
    }
