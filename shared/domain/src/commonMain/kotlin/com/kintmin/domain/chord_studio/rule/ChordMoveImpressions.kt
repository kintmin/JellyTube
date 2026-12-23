package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEvidence.ANALYSIS
import com.kintmin.domain.chord_studio.model.ChordEvidence.CONVENTION
import com.kintmin.domain.chord_studio.model.ChordEvidence.LITERATURE
import com.kintmin.domain.chord_studio.model.ChordEvidence.PROPOSAL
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
import com.kintmin.musictheory.ChordMove

/** 앞 화음에서 이 길로 넘어갈 때의 느낌. 같은 화음도 어디서 왔느냐에 따라 다르게 들린다. */
val ChordMove.impression: ChordImpression
    get() = when (this) {
        ChordMove.MINOR_PLAGAL_RETURN -> ChordImpression(listOf(NOSTALGIC), ANALYSIS)
        ChordMove.AUTHENTIC_CADENCE -> ChordImpression(listOf(COZY), CONVENTION)
        ChordMove.MINOR_AUTHENTIC_CADENCE -> ChordImpression(listOf(SAD), CONVENTION)
        ChordMove.TRITONE_SUBSTITUTION -> ChordImpression(listOf(COOL), CONVENTION)
        ChordMove.LEADING_TONE_TO_MAJOR -> ChordImpression(listOf(BRIGHT), CONVENTION)
        ChordMove.LEADING_TONE_TO_MINOR -> ChordImpression(listOf(SAD), CONVENTION)
        ChordMove.AUGMENTED_RESOLUTION -> ChordImpression(listOf(BRIGHT), CONVENTION)
        ChordMove.AUGMENTED_SIXTH_RESOLUTION -> ChordImpression(listOf(BRIGHT), LITERATURE)
        ChordMove.TRISTAN_PROGRESSION -> ChordImpression(listOf(NOSTALGIC), LITERATURE)
        ChordMove.SUSPENSION_RESOLUTION -> ChordImpression(listOf(COZY), LITERATURE)
        ChordMove.DOMINANT_SUSPENSION_RESOLUTION -> ChordImpression(listOf(TENSE), LITERATURE)
        ChordMove.SUSPENDED_CADENCE -> ChordImpression(listOf(COZY), CONVENTION)
        ChordMove.SUSPENDED_NINTH_CADENCE -> ChordImpression(listOf(COZY), CONVENTION)
        ChordMove.RETURN -> ChordImpression(listOf(COZY), CONVENTION)
        ChordMove.DOMINANT -> ChordImpression(listOf(BRIGHT), CONVENTION)
        ChordMove.DOMINANT_SEVENTH -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordMove.SUBDOMINANT -> ChordImpression(listOf(COZY), CONVENTION)
        ChordMove.SUPERTONIC_NINTH -> ChordImpression(listOf(COZY), CONVENTION)
        ChordMove.RELATIVE_MINOR -> ChordImpression(listOf(NOSTALGIC), CONVENTION)
        ChordMove.MEDIANT -> ChordImpression(listOf(SAD), ANALYSIS)
        ChordMove.BORROWED_SUBDOMINANT -> ChordImpression(listOf(NOSTALGIC), CONVENTION)
        ChordMove.PARALLEL_MINOR -> ChordImpression(listOf(SAD), CONVENTION)
        ChordMove.LYDIAN_SUPERTONIC -> ChordImpression(listOf(BRIGHT), CONVENTION)
        ChordMove.MIXOLYDIAN_DOMINANT -> ChordImpression(listOf(COOL), PROPOSAL)
        ChordMove.FLAT_SEVENTH -> ChordImpression(listOf(GRAND), CONVENTION)
        ChordMove.BLUES_SUBDOMINANT -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordMove.CHROMATIC_SUBMEDIANT -> ChordImpression(listOf(DREAMY), ANALYSIS)
        ChordMove.CHROMATIC_MEDIANT -> ChordImpression(listOf(DREAMY), ANALYSIS)
        ChordMove.HEXATONIC_POLE_OF_MAJOR -> ChordImpression(listOf(SCARY), ANALYSIS)
        ChordMove.TRITONE_SHIFT -> ChordImpression(listOf(STRANGE), ANALYSIS)
        ChordMove.RELATIVE_MAJOR -> ChordImpression(listOf(BRIGHT), CONVENTION)
        ChordMove.PICARDY_THIRD -> ChordImpression(listOf(BRIGHT), CONVENTION)
        ChordMove.SUBMEDIANT_OF_MINOR -> ChordImpression(listOf(COZY), CONVENTION)
        ChordMove.SUBMEDIANT_SEVENTH_OF_MINOR -> ChordImpression(listOf(NOSTALGIC), PROPOSAL)
        ChordMove.SUBDOMINANT_OF_MINOR -> ChordImpression(listOf(SAD), CONVENTION)
        ChordMove.MINOR_DOMINANT -> ChordImpression(listOf(COOL), PROPOSAL)
        ChordMove.SUBTONIC -> ChordImpression(listOf(GRAND), CONVENTION)
        ChordMove.SUPERTONIC_OF_MINOR -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordMove.DORIAN_SUBDOMINANT -> ChordImpression(listOf(DREAMY), ANALYSIS)
        ChordMove.DORIAN_NINTH -> ChordImpression(listOf(COZY), CONVENTION)
        ChordMove.NEAPOLITAN -> ChordImpression(listOf(SAD), LITERATURE)
        ChordMove.TARNHELM -> ChordImpression(listOf(SCARY), ANALYSIS)
        ChordMove.HEXATONIC_POLE_OF_MINOR -> ChordImpression(listOf(STRANGE), ANALYSIS)
        ChordMove.DECEPTIVE_CADENCE -> ChordImpression(listOf(NOSTALGIC), CONVENTION)
        ChordMove.MINOR_DECEPTIVE_CADENCE -> ChordImpression(listOf(STRANGE), CONVENTION)
        ChordMove.DOMINANT_CYCLE -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordMove.BLUES_FIVE_TO_FOUR -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordMove.MINOR_TWO_FIVE -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordMove.HOME_DOMINANT -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordMove.AUGMENTED_TO_MINOR -> ChordImpression(listOf(SAD), CONVENTION)
        ChordMove.NEAREST_MAJOR -> ChordImpression(listOf(BRIGHT), CONVENTION)
        ChordMove.NEAREST_MINOR -> ChordImpression(listOf(SAD), CONVENTION)
        ChordMove.PLANING_UP -> ChordImpression(listOf(DREAMY), CONVENTION)
        ChordMove.PLANING_DOWN -> ChordImpression(listOf(TENSE), CONVENTION)
        ChordMove.TWELVE_TONE -> ChordImpression(listOf(STRANGE), PROPOSAL)
    }
