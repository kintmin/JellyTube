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
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.musictheory.ChordMove

/** 이 연결이 유행한 시대와 흔히 쓰이는 장르. 장단을 가를 수 없는 화음은 화음 자체가 쓰인 때도 함께 담는다. */
val LinkedChord.styles: Map<ChordStyle, ChordEvidence>
    get() {
        val stylesOfMove = move?.styles ?: return chord.kind.styles
        return if (chord.kind.quality == null) chord.kind.styles + stylesOfMove else stylesOfMove
    }

/** 이렇게 잇는 방식이 생겨났거나 유행한 시대와 흔히 쓰이는 장르. 도착한 화음이 정하는 길이면 null 이다. */
val ChordMove.styles: Map<ChordStyle, ChordEvidence>?
    get() = when (this) {
        ChordMove.MINOR_PLAGAL_RETURN -> mapOf(ROMANTIC to LITERATURE, SCREEN to LITERATURE)
        ChordMove.AUTHENTIC_CADENCE -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE, POP to CONVENTION)
        ChordMove.MINOR_AUTHENTIC_CADENCE -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordMove.TRITONE_SUBSTITUTION -> mapOf(JAZZ to LITERATURE)
        ChordMove.BACKDOOR_CADENCE -> mapOf(JAZZ to LITERATURE)
        ChordMove.LEADING_TONE_TO_MAJOR -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordMove.LEADING_TONE_TO_MINOR -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE, ROMANTIC to LITERATURE)
        ChordMove.PASSING_DIMINISHED_RESOLUTION -> mapOf(JAZZ to LITERATURE)
        ChordMove.AUGMENTED_RESOLUTION -> mapOf(ROMANTIC to LITERATURE)
        ChordMove.AUGMENTED_SIXTH_RESOLUTION -> mapOf(CLASSICAL to LITERATURE, ROMANTIC to LITERATURE)
        ChordMove.TRISTAN_PROGRESSION -> mapOf(ROMANTIC to LITERATURE)
        ChordMove.SUSPENSION_RESOLUTION -> mapOf(
            BAROQUE to LITERATURE, CLASSICAL to LITERATURE, POP to CONVENTION, BALLAD to CONVENTION,
        )
        ChordMove.DOMINANT_SUSPENSION_RESOLUTION -> mapOf(JAZZ to LITERATURE, SOUL to CONVENTION)
        ChordMove.SUSPENDED_CADENCE -> mapOf(JAZZ to CONVENTION, SOUL to CONVENTION)
        ChordMove.SUSPENDED_NINTH_CADENCE -> mapOf(JAZZ to CONVENTION, SOUL to CONVENTION)
        ChordMove.RETURN -> null
        ChordMove.DOMINANT -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE, POP to CONVENTION, ROCK to STATISTICS)
        ChordMove.DOMINANT_SEVENTH -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordMove.SUBDOMINANT -> mapOf(CLASSICAL to LITERATURE, POP to CONVENTION, ROCK to STATISTICS)
        ChordMove.SUPERTONIC -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE, POP to CONVENTION)
        ChordMove.SUPERTONIC_NINTH -> mapOf(JAZZ to CONVENTION, SOUL to CONVENTION)
        ChordMove.RELATIVE_MINOR -> mapOf(POP to LITERATURE, BALLAD to CONVENTION)
        ChordMove.MEDIANT -> mapOf(BALLAD to CONVENTION, SCREEN to LITERATURE)
        ChordMove.SUBDOMINANT_TO_MEDIANT -> mapOf(JAZZ to CONVENTION, POP to CONVENTION, BALLAD to CONVENTION, SOUL to LITERATURE)
        ChordMove.BORROWED_SUBDOMINANT -> mapOf(ROMANTIC to LITERATURE, POP to CONVENTION, BALLAD to CONVENTION)
        ChordMove.PARALLEL_MINOR -> mapOf(ROMANTIC to LITERATURE)
        ChordMove.LYDIAN_SUPERTONIC -> mapOf(IMPRESSIONIST to LITERATURE, SCREEN to LITERATURE)
        ChordMove.MIXOLYDIAN_DOMINANT -> emptyMap()
        ChordMove.FLAT_SEVENTH -> mapOf(ROCK to STATISTICS)
        ChordMove.FLAT_MEDIANT -> mapOf(POP to LITERATURE, ROCK to STATISTICS)
        ChordMove.MAJOR_SUBMEDIANT -> mapOf(ROMANTIC to LITERATURE, POP to CONVENTION)
        ChordMove.BLUES_SUBDOMINANT -> mapOf(BLUES to LITERATURE)
        ChordMove.CHROMATIC_SUBMEDIANT -> mapOf(ROMANTIC to LITERATURE, SCREEN to LITERATURE)
        ChordMove.CHROMATIC_MEDIANT -> mapOf(ROMANTIC to LITERATURE, SCREEN to LITERATURE)
        ChordMove.HEXATONIC_POLE_OF_MAJOR -> mapOf(ROMANTIC to LITERATURE, SCREEN to LITERATURE)
        ChordMove.TRITONE_SHIFT -> mapOf(MODERN to LITERATURE, SCREEN to LITERATURE)
        ChordMove.LEADING_HALF_DIMINISHED -> mapOf(JAZZ to LITERATURE)
        ChordMove.TRITONE_HALF_DIMINISHED -> mapOf(BAROQUE to LITERATURE, JAZZ to LITERATURE)
        ChordMove.TURNAROUND_DIMINISHED -> mapOf(JAZZ to LITERATURE)
        ChordMove.RELATIVE_MAJOR -> mapOf(POP to CONVENTION, BALLAD to CONVENTION)
        ChordMove.PICARDY_THIRD -> mapOf(BAROQUE to LITERATURE)
        ChordMove.SUBMEDIANT_OF_MINOR -> mapOf(POP to CONVENTION, ROCK to LITERATURE)
        ChordMove.SUBMEDIANT_SEVENTH_OF_MINOR -> mapOf(BALLAD to CONVENTION)
        ChordMove.SUBDOMINANT_OF_MINOR -> mapOf(CLASSICAL to LITERATURE, BLUES to LITERATURE)
        ChordMove.MINOR_DOMINANT -> emptyMap()
        ChordMove.SUBTONIC -> mapOf(ROCK to LITERATURE)
        ChordMove.SUPERTONIC_OF_MINOR -> mapOf(JAZZ to LITERATURE)
        ChordMove.DORIAN_SUBDOMINANT -> mapOf(SCREEN to LITERATURE)
        ChordMove.DORIAN_NINTH -> mapOf(JAZZ to LITERATURE, SOUL to CONVENTION)
        ChordMove.NEAPOLITAN -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordMove.TARNHELM -> mapOf(ROMANTIC to LITERATURE, SCREEN to LITERATURE)
        ChordMove.HEXATONIC_POLE_OF_MINOR -> mapOf(ROMANTIC to LITERATURE, SCREEN to LITERATURE)
        ChordMove.MEDIANT_TO_SUPERTONIC -> mapOf(JAZZ to LITERATURE, POP to CONVENTION, BALLAD to CONVENTION, SOUL to LITERATURE)
        ChordMove.SUPERTONIC_TO_MINOR_SUBDOMINANT -> mapOf(JAZZ to CONVENTION, POP to CONVENTION, BALLAD to CONVENTION)
        ChordMove.MINOR_PLAGAL_CADENCE -> mapOf(BAROQUE to LITERATURE, POP to LITERATURE, BALLAD to CONVENTION, SCREEN to LITERATURE)
        ChordMove.MINOR_SUBDOMINANT_TO_DOMINANT -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE, POP to CONVENTION, BALLAD to CONVENTION)
        ChordMove.HALF_DIMINISHED_BELOW -> mapOf(JAZZ to CONVENTION)
        ChordMove.PASSING_DIMINISHED_DOWN -> mapOf(JAZZ to LITERATURE)
        ChordMove.DECEPTIVE_CADENCE -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordMove.MINOR_DECEPTIVE_CADENCE -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE)
        ChordMove.DOMINANT_CYCLE -> mapOf(JAZZ to LITERATURE, BLUES to CONVENTION)
        ChordMove.BLUES_FIVE_TO_FOUR -> mapOf(BLUES to LITERATURE, ROCK to CONVENTION)
        ChordMove.TWO_FIVE -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE, JAZZ to STATISTICS, POP to CONVENTION)
        ChordMove.MINOR_TWO_FIVE -> mapOf(JAZZ to LITERATURE)
        ChordMove.HALF_DIMINISHED_DESCENT -> mapOf(JAZZ to LITERATURE)
        ChordMove.DOMINANT_TO_MEDIANT -> mapOf(JAZZ to LITERATURE, POP to LITERATURE, BALLAD to CONVENTION)
        ChordMove.DOMINANT_TO_SUBDOMINANT -> mapOf(BLUES to LITERATURE, ROCK to STATISTICS)
        ChordMove.DOMINANT_TO_SUPERTONIC -> mapOf(JAZZ to LITERATURE)
        ChordMove.BACK_TO_SUPERTONIC -> mapOf(JAZZ to CONVENTION)
        ChordMove.BIRD_CHANGES -> mapOf(JAZZ to LITERATURE)
        ChordMove.PASSING_DIMINISHED_UP -> mapOf(CLASSICAL to LITERATURE, JAZZ to LITERATURE, BLUES to LITERATURE, SOUL to CONVENTION)
        ChordMove.HOME_DOMINANT -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE, JAZZ to CONVENTION, POP to CONVENTION)
        ChordMove.AUGMENTED_TO_MINOR -> mapOf(ROMANTIC to LITERATURE)
        ChordMove.SUBDOMINANT_TO_DOMINANT -> mapOf(BAROQUE to LITERATURE, CLASSICAL to LITERATURE, JAZZ to LITERATURE, POP to LITERATURE)
        ChordMove.DOMINANT_OF_SUBDOMINANT -> mapOf(CLASSICAL to LITERATURE, JAZZ to LITERATURE, BLUES to LITERATURE, POP to LITERATURE)
        ChordMove.DOMINANT_OF_SUPERTONIC -> mapOf(JAZZ to LITERATURE, BLUES to LITERATURE)
        ChordMove.DOMINANT_OF_SUBMEDIANT -> mapOf(JAZZ to LITERATURE, POP to LITERATURE, BALLAD to CONVENTION)
        ChordMove.FLAT_SUBMEDIANT_TO_DOMINANT -> mapOf(CLASSICAL to LITERATURE, POP to CONVENTION, SOUL to LITERATURE)
        ChordMove.COLTRANE_CHANGES -> mapOf(JAZZ to LITERATURE)
        ChordMove.MINOR_BLUES_SUBMEDIANT -> mapOf(JAZZ to LITERATURE, BLUES to LITERATURE)
        ChordMove.TRITONE_TWO_FIVE -> mapOf(JAZZ to LITERATURE)
        ChordMove.LINE_CLICHE -> mapOf(JAZZ to LITERATURE, POP to LITERATURE, BALLAD to CONVENTION)
        ChordMove.TONIC_SUSPENSION -> mapOf(POP to CONVENTION, BALLAD to CONVENTION, ROCK to CONVENTION)
        ChordMove.SUSPENDED_DOMINANT -> mapOf(POP to CONVENTION, BALLAD to CONVENTION)
        ChordMove.SUBDOMINANT_TO_SUSPENDED_DOMINANT -> mapOf(POP to LITERATURE, SOUL to LITERATURE)
        ChordMove.SUSPENDED_TWO_FIVE -> mapOf(JAZZ to CONVENTION, SOUL to CONVENTION)
        ChordMove.NEAREST_MAJOR -> null
        ChordMove.NEAREST_MINOR -> null
        ChordMove.PLANING_UP -> mapOf(IMPRESSIONIST to LITERATURE)
        ChordMove.PLANING_DOWN -> mapOf(IMPRESSIONIST to LITERATURE)
        ChordMove.PLANING_UP_SEMITONE -> mapOf(IMPRESSIONIST to LITERATURE, JAZZ to LITERATURE, POP to CONVENTION)
        ChordMove.TWELVE_TONE -> mapOf(MODERN to LITERATURE)
    }
