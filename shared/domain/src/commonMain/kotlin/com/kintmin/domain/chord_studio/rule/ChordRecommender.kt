package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordRecommendation
import com.kintmin.musictheory.ChordKind

/** [feeling] 이 대표 느낌인 화음부터 권한다. null 은 가리지 않는다는 뜻이다. */
fun recommendChords(feeling: ChordFeeling?, era: ChordEra?): ChordRecommendation {
    val felt = ChordKind.entries
        .filter { feeling == null || feeling in it.impression.feelings }
        .sortedBy { it.impression.feelings.indexOf(feeling) }
    val matched = felt.filter { era == null || era in it.impression.eras }
    return ChordRecommendation(chords = matched.ifEmpty { felt }, isEraIgnored = matched.isEmpty())
}
