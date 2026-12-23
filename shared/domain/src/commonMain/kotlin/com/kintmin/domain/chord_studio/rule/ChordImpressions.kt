package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordEra.CLASSICAL_AND_ROMANTIC
import com.kintmin.domain.chord_studio.model.ChordEra.CONTEMPORARY
import com.kintmin.domain.chord_studio.model.ChordEra.EARLY_20TH_CENTURY
import com.kintmin.domain.chord_studio.model.ChordEra.JAZZ
import com.kintmin.domain.chord_studio.model.ChordEra.POP_AND_ROCK
import com.kintmin.domain.chord_studio.model.ChordEra.SCREEN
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

private val EVERY_ERA = ChordEra.entries.toSet()

/** [STUDY] 의 출처는 Lahdelma 와 Eerola 의 단일 화음 연구(2014, 2016)다. */
val ChordKind.impression: ChordImpression
    get() = when (this) {
        ChordKind.MAJOR -> ChordImpression(listOf(BRIGHT, COZY), EVERY_ERA, STUDY)
        ChordKind.MINOR -> ChordImpression(listOf(SAD, NOSTALGIC), EVERY_ERA, STUDY)
        ChordKind.DIMINISHED -> ChordImpression(listOf(SCARY, TENSE), setOf(CLASSICAL_AND_ROMANTIC), CONVENTION)
        ChordKind.AUGMENTED -> ChordImpression(listOf(TENSE, STRANGE), setOf(CLASSICAL_AND_ROMANTIC, EARLY_20TH_CENTURY), STUDY)
        ChordKind.ADD_9 -> ChordImpression(listOf(BRIGHT, NOSTALGIC), setOf(POP_AND_ROCK), CONVENTION)
        ChordKind.MINOR_ADD_9 -> ChordImpression(listOf(SAD, NOSTALGIC), setOf(POP_AND_ROCK, SCREEN), CONVENTION)
        ChordKind.MINOR_6 -> ChordImpression(listOf(SAD, COOL), setOf(JAZZ), CONVENTION)
        ChordKind.SIX_NINE -> ChordImpression(listOf(BRIGHT, COZY), setOf(JAZZ), CONVENTION)
        ChordKind.MAJOR_7 -> ChordImpression(listOf(NOSTALGIC, COZY), setOf(JAZZ, POP_AND_ROCK), STUDY)
        ChordKind.MINOR_7 -> ChordImpression(listOf(COZY, NOSTALGIC), setOf(JAZZ, POP_AND_ROCK), STUDY)
        ChordKind.DOMINANT_7 -> ChordImpression(listOf(TENSE), setOf(CLASSICAL_AND_ROMANTIC, JAZZ), STUDY)
        ChordKind.MINOR_MAJOR_7 -> ChordImpression(listOf(TENSE, SAD), setOf(JAZZ, SCREEN), CONVENTION)
        ChordKind.HALF_DIMINISHED_7 -> ChordImpression(listOf(NOSTALGIC, TENSE), setOf(CLASSICAL_AND_ROMANTIC, JAZZ), CONVENTION)
        ChordKind.DIMINISHED_7 -> ChordImpression(listOf(TENSE, SCARY), setOf(CLASSICAL_AND_ROMANTIC, SCREEN), CONVENTION)
        ChordKind.MAJOR_9 -> ChordImpression(listOf(BRIGHT, COZY), setOf(JAZZ, POP_AND_ROCK), STUDY)
        ChordKind.MINOR_9 -> ChordImpression(listOf(COZY, NOSTALGIC), setOf(JAZZ, POP_AND_ROCK), STUDY)
        ChordKind.DOMINANT_7_SHARP_9 -> ChordImpression(listOf(TENSE), setOf(POP_AND_ROCK), CONVENTION)
        ChordKind.MINOR_11 -> ChordImpression(listOf(COZY, DREAMY), setOf(JAZZ, POP_AND_ROCK), CONVENTION)
        ChordKind.MAJOR_7_SHARP_11 -> ChordImpression(listOf(DREAMY, BRIGHT), setOf(SCREEN), CONVENTION)
        ChordKind.DOMINANT_13 -> ChordImpression(listOf(BRIGHT, COZY), setOf(JAZZ, POP_AND_ROCK), CONVENTION)

        ChordKind.SUS_4 -> ChordImpression(listOf(COOL, BRIGHT), setOf(POP_AND_ROCK), CONVENTION)
        ChordKind.SUS_2 -> ChordImpression(listOf(COOL, DREAMY), setOf(POP_AND_ROCK), CONVENTION)
        ChordKind.QUARTAL -> ChordImpression(listOf(COOL), setOf(EARLY_20TH_CENTURY, JAZZ), CONVENTION)
        ChordKind.SO_WHAT -> ChordImpression(listOf(COOL, COZY), setOf(JAZZ), CONVENTION)
        ChordKind.QUINTAL -> ChordImpression(listOf(GRAND, COOL), setOf(EARLY_20TH_CENTURY, SCREEN), CONVENTION)
        ChordKind.POWER -> ChordImpression(listOf(GRAND), setOf(POP_AND_ROCK, SCREEN), CONVENTION)

        ChordKind.WHOLE_TONE_CLUSTER -> ChordImpression(listOf(DREAMY, STRANGE), setOf(EARLY_20TH_CENTURY, CONTEMPORARY), CONVENTION)
        ChordKind.PENTATONIC_CLUSTER -> ChordImpression(listOf(DREAMY, BRIGHT), setOf(EARLY_20TH_CENTURY, CONTEMPORARY), CONVENTION)
        ChordKind.SPREAD_CLUSTER -> ChordImpression(listOf(COOL, STRANGE), setOf(CONTEMPORARY), CONVENTION)
        ChordKind.SEMITONE_CLUSTER -> ChordImpression(listOf(SCARY, TENSE), setOf(CONTEMPORARY, SCREEN), CONVENTION)
        ChordKind.EIGHT_NOTE_CLUSTER -> ChordImpression(listOf(SCARY, GRAND), setOf(EARLY_20TH_CENTURY, CONTEMPORARY), CONVENTION)

        ChordKind.POLYCHORD -> ChordImpression(listOf(DREAMY, GRAND), setOf(EARLY_20TH_CENTURY, SCREEN), CONVENTION)
        ChordKind.PETRUSHKA -> ChordImpression(listOf(STRANGE, TENSE), setOf(EARLY_20TH_CENTURY), CONVENTION)
        ChordKind.WHOLE_TONE -> ChordImpression(listOf(DREAMY, STRANGE), setOf(EARLY_20TH_CENTURY), CONVENTION)
        ChordKind.MYSTIC -> ChordImpression(listOf(DREAMY, STRANGE), setOf(EARLY_20TH_CENTURY), CONVENTION)
        ChordKind.VIENNESE_TRICHORD -> ChordImpression(listOf(COOL, STRANGE), setOf(EARLY_20TH_CENTURY), CONVENTION)
    }
