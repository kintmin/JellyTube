package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.ADD_AND_OMIT
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.DANCE
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.EXPERIMENT
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.MOTION
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.ORDER_AND_TIME
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup.RHYTHM

/** 화음을 치는 방식. [beatsPerBar] 는 한 마디를 몇으로 세는지가 정해진 방식에만 있고, 나머지는 곡의 박자로 친다. */
enum class ChordPattern(override val group: ChordTechniqueGroup, val beatsPerBar: Int? = null) : ChordTechnique {
    /** 한꺼번에 눌러 그대로 울린다. 다른 방식을 고르지 않은 상태다. */
    BLOCK(MOTION),
    UPWARD(MOTION),
    DOWNWARD(MOTION),
    UP_AND_DOWN(MOTION),
    ALBERTI_BASS(MOTION),
    PRELUDE(MOTION),
    NOCTURNE(MOTION),
    PULSE(MOTION),
    INVERSIONS(MOTION),
    PEDAL_POINT(MOTION),
    CANON(MOTION),
    CONTRARY_MOTION(MOTION),
    CHIP_ARPEGGIO(MOTION),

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
    CHACONNE(ORDER_AND_TIME, beatsPerBar = 3),

    /** 멜로디가 쉬는 자리에서 방금 부른 토막을 받아 대답한다. */
    CALL_AND_RESPONSE(ORDER_AND_TIME),

    OFF_BEAT(RHYTHM),

    /** 다음 화음을 반 박 먼저 친다. */
    ANTICIPATION(RHYTHM),
    SWING(RHYTHM),
    CHARLESTON(RHYTHM),
    TRESILLO(RHYTHM, beatsPerBar = 4),
    COMPOUND_METER(RHYTHM),
    HEMIOLA(RHYTHM, beatsPerBar = 3),
    THREE_AGAINST_TWO(RHYTHM),
    FOUR_AGAINST_THREE(RHYTHM),
    POLYMETER(RHYTHM),
    FIVE_FOUR(RHYTHM, beatsPerBar = 5),
    SEVEN_EIGHT(RHYTHM, beatsPerBar = 7),
    DISPLACEMENT(RHYTHM),
    FRENCH_OVERTURE(RHYTHM),

    WALTZ(DANCE, beatsPerBar = 3),
    MAZURKA(DANCE, beatsPerBar = 3),
    MINUET(DANCE, beatsPerBar = 3),
    POLONAISE(DANCE, beatsPerBar = 3),
    HABANERA(DANCE, beatsPerBar = 4),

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
    QUARTER_TONES(EXPERIMENT),
    TINTINNABULI(EXPERIMENT),
    ;

    /** 뒤집은 가락은 다른 화음이 되고 음을 줄 세우는 방식에는 화음마다의 칸이 없어, 베이스를 두지 않는다. */
    val hasBass: Boolean get() = this != MELODIC_INVERSION && this != TWELVE_TONE_ROW && this != TOTAL_SERIALISM

    companion object {
        /** 화음의 음을 빠뜨리지도 더하지도 않아, 화음 하나가 어떤 소리인지 들어 볼 때 쓸 수 있는 방식. */
        val FAITHFUL = listOf(BLOCK, UP_AND_DOWN, PULSE, WALTZ, PHASE)
    }
}
