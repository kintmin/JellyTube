package com.kintmin.domain.chord_studio.model

enum class ChordSubstitution : ChordChange {
    /** 다음 화음의 딸림7화음을 사이에 끼운다. */
    SECONDARY_DOMINANT,

    /** 다음 화음보다 반음 위의 속7화음을 사이에 끼운다. */
    TRITONE_SUBSTITUTE,

    /** 맨 위 음은 두고 그 아래 화음을 바꾼다. */
    REHARMONIZATION,
    EXTENSION,

    /** 다음 화음까지 모든 성부가 반음씩 다가간다. */
    CHROMATIC_SLIDE,

    /** 첫 화음의 모양을 그대로 옮긴다. */
    PLANING,
    QUARTAL,
    QUINTAL,
    CLUSTER,
    POLYTONAL,
    ATONAL,
    ;

    override val group: ChordTechniqueGroup get() = ChordTechniqueGroup.SUBSTITUTION
}
