package com.kintmin.domain.chord_studio.rule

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
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.musictheory.ChordKind

/** 이 화음이 생겨났거나 유행한 시대와 흔히 쓰이는 장르. */
val ChordKind.styles: Map<ChordStyle, ChordEvidence>
    get() = when (this) {
        ChordKind.MAJOR -> mapOf(
            BAROQUE to LITERATURE, CLASSICAL to STATISTICS, POP to STATISTICS, BALLAD to STATISTICS, ROCK to STATISTICS,
        )
        ChordKind.MINOR -> mapOf(BAROQUE to LITERATURE, ROMANTIC to STATISTICS, BLUES to LITERATURE, POP to STATISTICS, ROCK to LITERATURE)
        ChordKind.DIMINISHED -> mapOf(BAROQUE to LITERATURE)
        ChordKind.AUGMENTED -> mapOf(ROMANTIC to LITERATURE, IMPRESSIONIST to LITERATURE)
        ChordKind.ADD_9 -> mapOf(POP to LITERATURE, BALLAD to CONVENTION, ROCK to LITERATURE)
        ChordKind.MINOR_ADD_9 -> mapOf(POP to LITERATURE, BALLAD to CONVENTION, SCREEN to CONVENTION)
        ChordKind.ADD_11 -> mapOf(POP to LITERATURE, ROCK to CONVENTION)
        ChordKind.MAJOR_6 -> mapOf(IMPRESSIONIST to LITERATURE, JAZZ to LITERATURE, POP to LITERATURE)
        ChordKind.MINOR_6 -> mapOf(JAZZ to CONVENTION)
        ChordKind.SIX_NINE -> mapOf(JAZZ to LITERATURE)
        ChordKind.MAJOR_7 -> mapOf(
            IMPRESSIONIST to LITERATURE, JAZZ to LITERATURE, POP to LITERATURE, BALLAD to CONVENTION, SOUL to LITERATURE,
        )
        ChordKind.MINOR_7 -> mapOf(JAZZ to LITERATURE, POP to STATISTICS, BALLAD to CONVENTION, SOUL to STATISTICS)
        ChordKind.DOMINANT_7 -> mapOf(
            BAROQUE to LITERATURE, CLASSICAL to LITERATURE, JAZZ to STATISTICS, BLUES to STATISTICS, ROCK to LITERATURE,
        )
        ChordKind.MINOR_MAJOR_7 -> mapOf(ROMANTIC to LITERATURE, JAZZ to LITERATURE, SCREEN to LITERATURE)
        ChordKind.HALF_DIMINISHED_7 -> mapOf(ROMANTIC to LITERATURE, JAZZ to LITERATURE)
        ChordKind.DIMINISHED_7 -> mapOf(
            BAROQUE to LITERATURE, CLASSICAL to LITERATURE, ROMANTIC to LITERATURE, JAZZ to LITERATURE, BLUES to CONVENTION,
            SCREEN to LITERATURE,
        )
        ChordKind.MAJOR_9 -> mapOf(IMPRESSIONIST to LITERATURE, JAZZ to LITERATURE, SOUL to CONVENTION)
        ChordKind.MINOR_9 -> mapOf(JAZZ to CONVENTION, SOUL to CONVENTION)
        ChordKind.DOMINANT_9 -> mapOf(
            ROMANTIC to LITERATURE, IMPRESSIONIST to LITERATURE, JAZZ to CONVENTION, BLUES to CONVENTION, SOUL to LITERATURE,
        )
        ChordKind.MINOR_MAJOR_9 -> mapOf(JAZZ to CONVENTION, SCREEN to LITERATURE)
        ChordKind.DOMINANT_7_FLAT_9 -> mapOf(JAZZ to LITERATURE, SOUL to CONVENTION)
        ChordKind.DOMINANT_7_SHARP_9 -> mapOf(JAZZ to LITERATURE, BLUES to LITERATURE, ROCK to LITERATURE, SOUL to LITERATURE)
        ChordKind.MINOR_11 -> mapOf(JAZZ to LITERATURE, SOUL to CONVENTION)
        ChordKind.MAJOR_7_SHARP_11 -> mapOf(JAZZ to LITERATURE, SCREEN to LITERATURE)
        ChordKind.DOMINANT_9_SHARP_11 -> mapOf(JAZZ to CONVENTION)
        ChordKind.DOMINANT_13 -> mapOf(IMPRESSIONIST to LITERATURE, JAZZ to LITERATURE, BLUES to CONVENTION, SOUL to CONVENTION)
        ChordKind.DOMINANT_7_FLAT_13 -> mapOf(JAZZ to CONVENTION)
        ChordKind.SUS_4 -> mapOf(POP to LITERATURE, BALLAD to CONVENTION, ROCK to CONVENTION)
        ChordKind.SUS_2 -> mapOf(POP to CONVENTION, BALLAD to CONVENTION, ROCK to CONVENTION)
        ChordKind.DOMINANT_7_SUS_4 -> mapOf(JAZZ to LITERATURE, POP to CONVENTION, SOUL to CONVENTION)
        ChordKind.DOMINANT_9_SUS_4 -> mapOf(JAZZ to LITERATURE, POP to LITERATURE, BALLAD to CONVENTION, SOUL to LITERATURE)
        ChordKind.QUARTAL -> mapOf(IMPRESSIONIST to LITERATURE, MODERN to LITERATURE, JAZZ to LITERATURE, SCREEN to LITERATURE)
        ChordKind.SO_WHAT -> mapOf(JAZZ to LITERATURE)
        ChordKind.QUINTAL -> mapOf(IMPRESSIONIST to LITERATURE)
        ChordKind.POWER -> mapOf(BALLAD to CONVENTION, ROCK to LITERATURE)
        ChordKind.TRITONE_POWER -> mapOf(ROCK to LITERATURE)
        ChordKind.WHOLE_TONE_CLUSTER -> mapOf(IMPRESSIONIST to LITERATURE)
        ChordKind.PENTATONIC_CLUSTER -> mapOf(IMPRESSIONIST to LITERATURE)
        ChordKind.DIATONIC_CLUSTER -> mapOf(MODERN to LITERATURE)
        ChordKind.SPREAD_CLUSTER -> mapOf(MODERN to LITERATURE)
        ChordKind.SEMITONE_CLUSTER -> mapOf(MODERN to LITERATURE, SCREEN to LITERATURE)
        ChordKind.EIGHT_NOTE_CLUSTER -> mapOf(MODERN to LITERATURE, SCREEN to LITERATURE)
        ChordKind.CHAOS -> mapOf(BAROQUE to LITERATURE)
        ChordKind.POLYCHORD -> mapOf(MODERN to LITERATURE, JAZZ to LITERATURE, SCREEN to LITERATURE)
        ChordKind.PETRUSHKA -> mapOf(IMPRESSIONIST to LITERATURE, MODERN to LITERATURE)
        ChordKind.ELEKTRA -> mapOf(MODERN to LITERATURE)
        ChordKind.AUGURS -> mapOf(MODERN to LITERATURE)
        ChordKind.BRIDGE -> mapOf(MODERN to LITERATURE)
        ChordKind.WHOLE_TONE -> mapOf(
            CLASSICAL to LITERATURE, ROMANTIC to LITERATURE, IMPRESSIONIST to LITERATURE, JAZZ to CONVENTION, SCREEN to LITERATURE,
        )
        ChordKind.WHOLE_TONE_ALL -> mapOf(IMPRESSIONIST to LITERATURE)
        ChordKind.TRISTAN -> mapOf(ROMANTIC to LITERATURE)
        ChordKind.MYSTIC -> mapOf(MODERN to LITERATURE, JAZZ to LITERATURE)
        ChordKind.FARBEN -> mapOf(MODERN to LITERATURE)
        ChordKind.VIENNESE_TRICHORD -> mapOf(MODERN to LITERATURE, JAZZ to LITERATURE)
        ChordKind.DREAM -> mapOf(MODERN to LITERATURE)
        ChordKind.OVERTONE -> mapOf(MODERN to LITERATURE)
    }
