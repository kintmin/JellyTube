package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEvidence.CONVENTION
import com.kintmin.domain.chord_studio.model.ChordEvidence.STUDY
import com.kintmin.domain.chord_studio.model.ChordFeeling.BRIGHT
import com.kintmin.domain.chord_studio.model.ChordFeeling.COOL
import com.kintmin.domain.chord_studio.model.ChordFeeling.COZY
import com.kintmin.domain.chord_studio.model.ChordFeeling.DREAMY
import com.kintmin.domain.chord_studio.model.ChordFeeling.GRAND
import com.kintmin.domain.chord_studio.model.ChordFeeling.NOSTALGIC
import com.kintmin.domain.chord_studio.model.ChordFeeling.SAD
import com.kintmin.domain.chord_studio.model.ChordFeeling.SCARY
import com.kintmin.domain.chord_studio.model.ChordFeeling.STRANGE
import com.kintmin.domain.chord_studio.model.ChordFeeling.TENSE
import com.kintmin.domain.chord_studio.model.ChordImpression
import com.kintmin.musictheory.ChordKind

/** [STUDY] 의 출처는 Lahdelma 와 Eerola 의 단일 화음 연구(2014, 2016)다. */
val ChordKind.impression: ChordImpression
    get() = when (this) {
        ChordKind.MAJOR -> ChordImpression(listOf(BRIGHT, COZY), STUDY)
        ChordKind.MINOR -> ChordImpression(listOf(SAD, NOSTALGIC), STUDY)
        ChordKind.DIMINISHED -> ChordImpression(listOf(SCARY, TENSE), CONVENTION)
        ChordKind.AUGMENTED -> ChordImpression(listOf(TENSE, STRANGE), STUDY)
        ChordKind.ADD_9 -> ChordImpression(listOf(BRIGHT, NOSTALGIC), CONVENTION)
        ChordKind.MINOR_ADD_9 -> ChordImpression(listOf(SAD, NOSTALGIC), CONVENTION)
        ChordKind.ADD_11 -> ChordImpression(listOf(BRIGHT, TENSE), CONVENTION)
        ChordKind.MAJOR_6 -> ChordImpression(listOf(BRIGHT, NOSTALGIC), CONVENTION)
        ChordKind.MINOR_6 -> ChordImpression(listOf(SAD, COOL), CONVENTION)
        ChordKind.SIX_NINE -> ChordImpression(listOf(BRIGHT, COZY), CONVENTION)
        ChordKind.MAJOR_7 -> ChordImpression(listOf(NOSTALGIC, COZY), STUDY)
        ChordKind.MINOR_7 -> ChordImpression(listOf(COZY, NOSTALGIC), STUDY)
        ChordKind.DOMINANT_7 -> ChordImpression(listOf(TENSE), STUDY)
        ChordKind.MINOR_MAJOR_7 -> ChordImpression(listOf(TENSE, SAD), CONVENTION)
        ChordKind.HALF_DIMINISHED_7 -> ChordImpression(listOf(NOSTALGIC, TENSE), CONVENTION)
        ChordKind.DIMINISHED_7 -> ChordImpression(listOf(TENSE, SCARY), CONVENTION)
        ChordKind.MAJOR_9 -> ChordImpression(listOf(BRIGHT, COZY), STUDY)
        ChordKind.MINOR_9 -> ChordImpression(listOf(COZY, NOSTALGIC), STUDY)
        ChordKind.DOMINANT_9 -> ChordImpression(listOf(COZY, TENSE), CONVENTION)
        ChordKind.MINOR_MAJOR_9 -> ChordImpression(listOf(TENSE, COOL), CONVENTION)
        ChordKind.DOMINANT_7_FLAT_9 -> ChordImpression(listOf(TENSE, SCARY), CONVENTION)
        ChordKind.DOMINANT_7_SHARP_9 -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordKind.MINOR_11 -> ChordImpression(listOf(COZY, DREAMY), CONVENTION)
        ChordKind.MAJOR_7_SHARP_11 -> ChordImpression(listOf(DREAMY, BRIGHT), CONVENTION)
        ChordKind.DOMINANT_9_SHARP_11 -> ChordImpression(listOf(DREAMY, STRANGE), CONVENTION)
        ChordKind.DOMINANT_13 -> ChordImpression(listOf(BRIGHT, COZY), CONVENTION)
        ChordKind.DOMINANT_7_FLAT_13 -> ChordImpression(listOf(TENSE, SAD), CONVENTION)

        ChordKind.SUS_4 -> ChordImpression(listOf(COOL, BRIGHT), CONVENTION)
        ChordKind.SUS_2 -> ChordImpression(listOf(COOL, DREAMY), CONVENTION)
        ChordKind.DOMINANT_7_SUS_4 -> ChordImpression(listOf(COOL, COZY), CONVENTION)
        ChordKind.DOMINANT_9_SUS_4 -> ChordImpression(listOf(DREAMY, COOL), CONVENTION)
        ChordKind.QUARTAL -> ChordImpression(listOf(COOL), CONVENTION)
        ChordKind.SO_WHAT -> ChordImpression(listOf(COOL, COZY), CONVENTION)
        ChordKind.QUINTAL -> ChordImpression(listOf(GRAND, COOL), CONVENTION)
        ChordKind.POWER -> ChordImpression(listOf(GRAND, COOL), CONVENTION)
        ChordKind.TRITONE_POWER -> ChordImpression(listOf(SCARY, GRAND), CONVENTION)

        ChordKind.WHOLE_TONE_CLUSTER -> ChordImpression(listOf(DREAMY, STRANGE), CONVENTION)
        ChordKind.PENTATONIC_CLUSTER -> ChordImpression(listOf(DREAMY, BRIGHT), CONVENTION)
        ChordKind.DIATONIC_CLUSTER -> ChordImpression(listOf(COZY, DREAMY), CONVENTION)
        ChordKind.SPREAD_CLUSTER -> ChordImpression(listOf(COOL, STRANGE), CONVENTION)
        ChordKind.SEMITONE_CLUSTER -> ChordImpression(listOf(SCARY, TENSE), CONVENTION)
        ChordKind.EIGHT_NOTE_CLUSTER -> ChordImpression(listOf(SCARY, GRAND), CONVENTION)
        ChordKind.CHAOS -> ChordImpression(listOf(SCARY, STRANGE), CONVENTION)

        ChordKind.POLYCHORD -> ChordImpression(listOf(DREAMY, GRAND), CONVENTION)
        ChordKind.PETRUSHKA -> ChordImpression(listOf(STRANGE, TENSE), CONVENTION)
        ChordKind.ELEKTRA -> ChordImpression(listOf(SCARY, TENSE), CONVENTION)
        ChordKind.AUGURS -> ChordImpression(listOf(GRAND, SCARY), CONVENTION)
        ChordKind.BRIDGE -> ChordImpression(listOf(SAD, STRANGE), CONVENTION)
        ChordKind.WHOLE_TONE -> ChordImpression(listOf(DREAMY, STRANGE), CONVENTION)
        ChordKind.WHOLE_TONE_ALL -> ChordImpression(listOf(DREAMY, STRANGE), CONVENTION)
        ChordKind.TRISTAN -> ChordImpression(listOf(NOSTALGIC, TENSE), CONVENTION)
        ChordKind.MYSTIC -> ChordImpression(listOf(DREAMY, STRANGE), CONVENTION)
        ChordKind.FARBEN -> ChordImpression(listOf(COOL, STRANGE), CONVENTION)
        ChordKind.VIENNESE_TRICHORD -> ChordImpression(listOf(COOL, STRANGE), CONVENTION)
        ChordKind.DREAM -> ChordImpression(listOf(STRANGE, COOL), CONVENTION)
        ChordKind.OVERTONE -> ChordImpression(listOf(GRAND, BRIGHT), CONVENTION)
    }
