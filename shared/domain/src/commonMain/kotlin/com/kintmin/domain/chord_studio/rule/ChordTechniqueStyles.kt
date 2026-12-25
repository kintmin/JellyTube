package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordEra.BAROQUE
import com.kintmin.domain.chord_studio.model.ChordEra.CLASSICAL
import com.kintmin.domain.chord_studio.model.ChordEra.IMPRESSIONIST
import com.kintmin.domain.chord_studio.model.ChordEra.MODERN
import com.kintmin.domain.chord_studio.model.ChordEra.ROMANTIC
import com.kintmin.domain.chord_studio.model.ChordEvidence
import com.kintmin.domain.chord_studio.model.ChordEvidence.CONVENTION
import com.kintmin.domain.chord_studio.model.ChordEvidence.LITERATURE
import com.kintmin.domain.chord_studio.model.ChordEvidence.STATISTICS
import com.kintmin.domain.chord_studio.model.ChordGenre.BALLAD
import com.kintmin.domain.chord_studio.model.ChordGenre.BLUES
import com.kintmin.domain.chord_studio.model.ChordGenre.JAZZ
import com.kintmin.domain.chord_studio.model.ChordGenre.POP
import com.kintmin.domain.chord_studio.model.ChordGenre.ROCK
import com.kintmin.domain.chord_studio.model.ChordGenre.SCREEN
import com.kintmin.domain.chord_studio.model.ChordGenre.SOUL
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Scale

/** 이 방법이 생겨났거나 유행한 시대와 흔히 쓰이는 장르. */
val ChordTechnique.styles: Map<ChordStyle, ChordEvidence>
    get() = when (this) {
        is ChordVoicing -> styles
        is ChordBassLine -> styles
        is ChordPattern -> styles
        is ScaleChange -> scale.styles
        is ChordSubstitution -> styles
    }

private val ChordVoicing.styles: Map<ChordStyle, ChordEvidence>
    get() = when (this) {
        ChordVoicing.CLOSE -> emptyMap()
        ChordVoicing.OPEN -> mapOf(JAZZ to LITERATURE)
        ChordVoicing.SHELL -> mapOf(JAZZ to LITERATURE)
        ChordVoicing.WIDE -> mapOf(ROMANTIC to LITERATURE, JAZZ to LITERATURE, BALLAD to CONVENTION)
        ChordVoicing.THICK -> mapOf(CLASSICAL to LITERATURE, ROMANTIC to LITERATURE, SCREEN to CONVENTION)
        ChordVoicing.FOURTHS -> mapOf(JAZZ to LITERATURE)
        ChordVoicing.CLUSTER -> mapOf(JAZZ to LITERATURE)
    }

private val ChordBassLine.styles: Map<ChordStyle, ChordEvidence>
    get() = when (this) {
        ChordBassLine.ROOT_AND_FIFTH -> mapOf(JAZZ to LITERATURE, POP to CONVENTION)
        ChordBassLine.TENTHS -> mapOf(ROMANTIC to LITERATURE, BALLAD to CONVENTION)
        ChordBassLine.WALKING -> mapOf(JAZZ to LITERATURE, BLUES to LITERATURE)
    }

private val ChordPattern.styles: Map<ChordStyle, ChordEvidence>
    get() = when (this) {
        ChordPattern.BLOCK -> emptyMap()
        ChordPattern.UPWARD -> emptyMap()
        ChordPattern.DOWNWARD -> emptyMap()
        ChordPattern.UP_AND_DOWN -> mapOf(IMPRESSIONIST to LITERATURE, POP to CONVENTION, BALLAD to CONVENTION)
        ChordPattern.ALBERTI_BASS -> mapOf(CLASSICAL to LITERATURE)
        ChordPattern.PRELUDE -> mapOf(BAROQUE to LITERATURE)
        ChordPattern.NOCTURNE -> mapOf(ROMANTIC to LITERATURE, BALLAD to CONVENTION)
        ChordPattern.PULSE -> mapOf(POP to CONVENTION, ROCK to CONVENTION)
        ChordPattern.INVERSIONS -> emptyMap()
        ChordPattern.PEDAL_POINT -> mapOf(BAROQUE to LITERATURE, IMPRESSIONIST to LITERATURE, ROCK to CONVENTION)
        ChordPattern.CANON -> mapOf(BAROQUE to LITERATURE)
        ChordPattern.CONTRARY_MOTION -> mapOf(BAROQUE to LITERATURE)
        ChordPattern.CHIP_ARPEGGIO -> emptyMap()
        ChordPattern.PASSING_TONES -> mapOf(BAROQUE to LITERATURE)
        ChordPattern.NEIGHBOR_TONES -> emptyMap()
        ChordPattern.TRILL -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordPattern.OMITTED_THIRD -> mapOf(ROCK to LITERATURE)
        ChordPattern.ADDITIVE_PROCESS -> mapOf(MODERN to LITERATURE)
        ChordPattern.SUBTRACTIVE_PROCESS -> mapOf(MODERN to LITERATURE)
        ChordPattern.RETROGRADE -> mapOf(MODERN to LITERATURE)
        ChordPattern.MELODIC_INVERSION -> mapOf(BAROQUE to LITERATURE, MODERN to LITERATURE)
        ChordPattern.AUGMENTATION -> mapOf(BAROQUE to LITERATURE)
        ChordPattern.DIMINUTION -> mapOf(BAROQUE to LITERATURE)
        ChordPattern.FRAGMENTATION -> mapOf(CLASSICAL to LITERATURE)
        ChordPattern.SEQUENCE -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordPattern.CHACONNE -> mapOf(BAROQUE to LITERATURE)
        ChordPattern.CALL_AND_RESPONSE -> mapOf(BLUES to LITERATURE, JAZZ to LITERATURE, SOUL to LITERATURE)
        ChordPattern.OFF_BEAT -> mapOf(JAZZ to LITERATURE, SOUL to CONVENTION)
        ChordPattern.ANTICIPATION -> mapOf(POP to CONVENTION, ROCK to CONVENTION, SOUL to CONVENTION)
        ChordPattern.SWING -> mapOf(JAZZ to LITERATURE, BLUES to LITERATURE, SOUL to LITERATURE)
        ChordPattern.CHARLESTON -> mapOf(JAZZ to LITERATURE)
        ChordPattern.TRESILLO -> mapOf(POP to LITERATURE)
        ChordPattern.COMPOUND_METER -> mapOf(BLUES to CONVENTION, BALLAD to CONVENTION, SOUL to CONVENTION)
        ChordPattern.HEMIOLA -> mapOf(BAROQUE to LITERATURE, ROMANTIC to LITERATURE)
        ChordPattern.THREE_AGAINST_TWO -> mapOf(ROMANTIC to LITERATURE, IMPRESSIONIST to LITERATURE)
        ChordPattern.FOUR_AGAINST_THREE -> mapOf(ROMANTIC to LITERATURE, ROCK to LITERATURE)
        ChordPattern.POLYMETER -> mapOf(MODERN to LITERATURE, ROCK to LITERATURE)
        ChordPattern.FIVE_FOUR -> mapOf(ROMANTIC to LITERATURE, JAZZ to LITERATURE, SCREEN to LITERATURE)
        ChordPattern.SEVEN_EIGHT -> mapOf(MODERN to LITERATURE, ROCK to LITERATURE)
        ChordPattern.DISPLACEMENT -> mapOf(MODERN to LITERATURE)
        ChordPattern.FRENCH_OVERTURE -> mapOf(BAROQUE to LITERATURE)
        ChordPattern.WALTZ -> mapOf(ROMANTIC to LITERATURE)
        ChordPattern.MAZURKA -> mapOf(ROMANTIC to LITERATURE)
        ChordPattern.MINUET -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordPattern.POLONAISE -> mapOf(ROMANTIC to LITERATURE)
        ChordPattern.HABANERA -> mapOf(ROMANTIC to LITERATURE, IMPRESSIONIST to LITERATURE)
        ChordPattern.OSTINATO -> mapOf(IMPRESSIONIST to LITERATURE, MODERN to LITERATURE, SCREEN to LITERATURE)
        ChordPattern.PHASE -> mapOf(MODERN to LITERATURE)
        ChordPattern.TWELVE_TONE_ROW -> mapOf(MODERN to LITERATURE)
        ChordPattern.TOTAL_SERIALISM -> mapOf(MODERN to LITERATURE)
        ChordPattern.ALEATORIC -> mapOf(MODERN to LITERATURE)
        ChordPattern.STOCHASTIC -> mapOf(MODERN to LITERATURE)
        ChordPattern.CELLULAR_AUTOMATON -> mapOf(MODERN to LITERATURE)
        ChordPattern.AMBIENT -> mapOf(MODERN to LITERATURE, SCREEN to CONVENTION)
        ChordPattern.HARMONIC_SERIES -> mapOf(MODERN to LITERATURE)
        ChordPattern.QUARTER_TONES -> mapOf(MODERN to LITERATURE, SCREEN to LITERATURE)
        ChordPattern.TINTINNABULI -> mapOf(MODERN to LITERATURE)
    }

private val Scale.styles: Map<ChordStyle, ChordEvidence>
    get() = when (this) {
        Scale.IONIAN -> mapOf(CLASSICAL to STATISTICS)
        Scale.DORIAN -> mapOf(JAZZ to LITERATURE, SOUL to CONVENTION, SCREEN to CONVENTION)
        Scale.PHRYGIAN -> mapOf(ROCK to LITERATURE)
        Scale.LYDIAN -> mapOf(SCREEN to CONVENTION)
        Scale.MIXOLYDIAN -> mapOf(BLUES to CONVENTION, ROCK to CONVENTION)
        Scale.AEOLIAN -> mapOf(ROMANTIC to STATISTICS)
        Scale.LOCRIAN -> emptyMap()
        Scale.HARMONIC_MINOR -> mapOf(BAROQUE to LITERATURE)
        Scale.MELODIC_MINOR -> mapOf(BAROQUE to LITERATURE, JAZZ to CONVENTION)
        Scale.PENTATONIC -> mapOf(IMPRESSIONIST to LITERATURE, POP to CONVENTION, ROCK to CONVENTION)
        Scale.BLUES -> mapOf(BLUES to LITERATURE, ROCK to CONVENTION, SOUL to CONVENTION)
        Scale.WHOLE_TONE -> mapOf(IMPRESSIONIST to LITERATURE, SCREEN to CONVENTION)
        Scale.OCTATONIC -> mapOf(MODERN to LITERATURE, JAZZ to LITERATURE)
    }

private val ChordSubstitution.styles: Map<ChordStyle, ChordEvidence>
    get() = when (this) {
        ChordSubstitution.SECONDARY_DOMINANT -> mapOf(CLASSICAL to LITERATURE, JAZZ to LITERATURE)
        ChordSubstitution.TRITONE_SUBSTITUTE -> mapOf(JAZZ to LITERATURE)
        ChordSubstitution.REHARMONIZATION -> mapOf(JAZZ to CONVENTION)
        ChordSubstitution.EXTENSION -> mapOf(IMPRESSIONIST to LITERATURE, JAZZ to LITERATURE, SOUL to CONVENTION)
        ChordSubstitution.CHROMATIC_SLIDE -> mapOf(ROMANTIC to LITERATURE)
        ChordSubstitution.PLANING -> mapOf(IMPRESSIONIST to LITERATURE)
        ChordSubstitution.QUARTAL -> ChordKind.QUARTAL.styles
        ChordSubstitution.QUINTAL -> ChordKind.QUINTAL.styles
        ChordSubstitution.CLUSTER -> ChordKind.SEMITONE_CLUSTER.styles
        ChordSubstitution.POLYTONAL -> ChordKind.PETRUSHKA.styles
        ChordSubstitution.ATONAL -> mapOf(MODERN to LITERATURE)
    }
