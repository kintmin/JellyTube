package com.kintmin.domain.chord_studio.model

/** 베이스가 화음마다 짚는 음. 고르지 않으면 치는 방식이 정한 대로 짚는다. */
enum class ChordBassLine : ChordTechnique {
    /** 센박마다 근음과 5도를 번갈아 짚는다. */
    ROOT_AND_FIFTH,

    /** 1도, 5도, 8도, 10도로 펼쳐 오른다. */
    TENTHS,

    /** 박마다 한 음씩 다음 화음의 베이스까지 걸어간다. */
    WALKING,
    ;

    override val group: ChordTechniqueGroup get() = ChordTechniqueGroup.BASS
}
