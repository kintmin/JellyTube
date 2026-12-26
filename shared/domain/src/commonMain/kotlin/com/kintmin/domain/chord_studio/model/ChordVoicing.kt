package com.kintmin.domain.chord_studio.model

/** 같은 화음의 음을 어디에 놓는가. 어느 것이든 베이스는 근음을 짚는다. */
enum class ChordVoicing : ChordTechnique {
    /** 베이스 위에 나머지를 촘촘히 모은다. 다른 보이싱을 고르지 않은 상태다. */
    CLOSE,
    OPEN,

    /** 베이스 위에 화음의 성격을 정하는 3도와 7도만 남긴다. */
    SHELL,

    /** 1도, 5도, 10도로 벌린다. */
    WIDE,

    /** 같은 음을 여러 옥타브에 겹친다. */
    THICK,
    FOURTHS,
    CLUSTER,
    ;

    override val group: ChordTechniqueGroup get() = ChordTechniqueGroup.VOICING
}
