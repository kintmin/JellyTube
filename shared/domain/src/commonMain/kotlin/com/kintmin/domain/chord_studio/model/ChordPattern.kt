package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.ADD_AND_OMIT
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.DANCE
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.EXPERIMENT
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.MOTION
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.ORDER_AND_TIME
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.RHYTHM

/** 화음을 치는 방식. */
enum class ChordPattern(override val group: ChordTechniqueGroup) : ChordTechnique {
    /** 한꺼번에 눌러 그대로 울린다. 다른 방식을 고르지 않은 상태다. */
    BLOCK(MOTION),
    UPWARD(MOTION),
    DOWNWARD(MOTION),
    UP_AND_DOWN(MOTION),
    ALBERTI_BASS(MOTION),
    PRELUDE(MOTION),
    NOCTURNE(MOTION),
    PULSE(MOTION),
    OPEN_VOICING(MOTION),
    INVERSIONS(MOTION),
    PEDAL_POINT(MOTION),
    CANON(MOTION),
    CONTRARY_MOTION(MOTION),
    CHIP_ARPEGGIO(MOTION),
    OCTAVE_DOUBLING(MOTION),

    PASSING_TONES(ADD_AND_OMIT),
    NEIGHBOR_TONES(ADD_AND_OMIT),
    TRILL(ADD_AND_OMIT),
    OMITTED_THIRD(ADD_AND_OMIT),
    ADDITIVE_PROCESS(ADD_AND_OMIT),
    SUBTRACTIVE_PROCESS(ADD_AND_OMIT),

    RETROGRADE(ORDER_AND_TIME),
    MELODIC_INVERSION(ORDER_AND_TIME),
    AUGMENTATION(ORDER_AND_TIME),
    DIMINUTION(ORDER_AND_TIME),
    FRAGMENTATION(ORDER_AND_TIME),
    SEQUENCE(ORDER_AND_TIME),
    CHACONNE(ORDER_AND_TIME),

    SYNCOPATION(RHYTHM),
    SWING(RHYTHM),
    TRESILLO(RHYTHM),
    COMPOUND_METER(RHYTHM),
    HEMIOLA(RHYTHM),
    THREE_AGAINST_TWO(RHYTHM),
    POLYMETER(RHYTHM),
    SEVEN_EIGHT(RHYTHM),
    DISPLACEMENT(RHYTHM),
    FRENCH_OVERTURE(RHYTHM),

    WALTZ(DANCE),
    MAZURKA(DANCE),
    MINUET(DANCE),
    POLONAISE(DANCE),
    HABANERA(DANCE),

    OSTINATO(EXPERIMENT),

    /** 같은 음형 둘을 조금 다른 빠르기로 겹쳐 점점 어긋나게 한다. */
    PHASE(EXPERIMENT),
    TWELVE_TONE_ROW(EXPERIMENT),
    TOTAL_SERIALISM(EXPERIMENT),
    ALEATORIC(EXPERIMENT),
    STOCHASTIC(EXPERIMENT),
    CELLULAR_AUTOMATON(EXPERIMENT),
    AMBIENT(EXPERIMENT),
    HARMONIC_SERIES(EXPERIMENT),
    TINTINNABULI(EXPERIMENT),
    ;

    companion object {
        /** 화음의 음을 빠뜨리지도 더하지도 않아, 화음 하나가 어떤 소리인지 들어 볼 때 쓸 수 있는 방식. */
        val FAITHFUL = listOf(BLOCK, UP_AND_DOWN, PULSE, WALTZ, PHASE)
    }
}
