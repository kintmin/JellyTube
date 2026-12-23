package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordRecommendation
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.rule.recommendChords
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.musictheory.Pitch

data class ChordStudioUiState(
    val feeling: ChordFeeling? = ChordFeeling.BRIGHT,
    val era: ChordEra? = null,
    val pattern: ChordPattern = ChordPattern.BLOCK,
    /** 부드러운 소리는 배음이 적어 화음끼리의 차이가 작게 들린다. */
    val instrument: MelodyInstrument = MelodyInstrument.LEAD,
    val sounding: Sounding? = null,
    val openedSample: ChordSample? = null,
) {
    val recommendation: ChordRecommendation = recommendChords(feeling, era)

    fun chordToShow(sample: ChordSample): List<Pitch> =
        sounding?.takeIf { it.sample == sample }?.chord ?: sample.chords.first()

    data class Sounding(val sample: ChordSample, val chord: List<Pitch>)
}
