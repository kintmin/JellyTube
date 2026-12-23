package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.rule.recommendChords
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch

data class ChordStudioUiState(
    val feeling: ChordFeeling? = null,
    val style: ChordStyle? = null,
    val pattern: ChordPattern = ChordPattern.BLOCK,
    /** 부드러운 소리는 배음이 적어 화음끼리의 차이가 작게 들린다. */
    val instrument: MelodyInstrument = MelodyInstrument.LEAD,
    val sounding: Sounding? = null,
    val openedSample: ChordSample? = null,
) {
    val chords: List<ChordKind> = recommendChords(feeling, style)

    /** 지금 고른 것에서 느낌이나 시대, 장르 하나만 바꾸면 나올 화음 수. */
    fun chordCount(feeling: ChordFeeling? = this.feeling, style: ChordStyle? = this.style): Int =
        recommendChords(feeling, style).size

    fun chordToShow(sample: ChordSample): List<Pitch> =
        sounding?.takeIf { it.sample == sample }?.chord ?: sample.chords.first()

    data class Sounding(val sample: ChordSample, val chord: List<Pitch>)
}
