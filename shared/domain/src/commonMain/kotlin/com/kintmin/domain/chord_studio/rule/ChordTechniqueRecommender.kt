package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.musictheory.Scale

/**
 * [progression] 에 겹쳐 쓸 방법들을 묶음 순서로 준다. 장음계인 화음을 장음계로 옮기는 것처럼 음이 그대로인 방법은 뺀다.
 */
fun recommendTechniques(progression: ChordProgression): List<ChordTechnique> {
    val original = voicedProgressionOf(voiceChords(progression.chords))
    val changes = Scale.entries.map(::ScaleChange) + ChordSubstitution.entries
    return (ChordPattern.entries - ChordPattern.BLOCK) + changes.filter { change ->
        original.changedBy(change).chords.map { it.full } != original.chords.map { it.full }
    }
}
