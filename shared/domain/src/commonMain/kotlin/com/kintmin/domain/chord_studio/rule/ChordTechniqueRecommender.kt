package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.musictheory.Scale

/** [progression] 에 겹쳐 쓸 방법들을 묶음 순서로 준다. 장음계인 화음을 장음계로 옮기는 것처럼 음이 그대로인 방법은 뺀다. */
fun recommendTechniques(progression: ChordProgression, placement: ChordPlacement?): List<ChordTechnique> {
    fun voicedIn(voicing: ChordVoicing) =
        voicedProgressionOf(ChordSample.Varied(progression, ChordVariation(voicing = voicing)), placement)

    val original = voicedIn(ChordVoicing.CLOSE)
    fun VoicedProgression.isDifferent() = chords.map { it.keys.all } != original.chords.map { it.keys.all }
    val changes = Scale.entries.map(::ScaleChange) + ChordSubstitution.entries
    return ChordVoicing.entries.filter { voicedIn(it).isDifferent() } +
        ChordBassLine.entries +
        (ChordPattern.entries - ChordPattern.BLOCK) +
        changes.filter { original.changedBy(it).isDifferent() }
}
