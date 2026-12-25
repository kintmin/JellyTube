package com.kintmin.domain.chord_studio.model

/** 이은 화음에 겹쳐 쓰는 방법들. 바꾼 화음을 [voicing] 으로 놓고 [pattern] 으로 친다. */
data class ChordVariation(
    val change: ChordChange? = null,
    val voicing: ChordVoicing = ChordVoicing.CLOSE,
    val pattern: ChordPattern = ChordPattern.BLOCK,
    val tempo: ChordTempo = ChordTempo.MODERATE,
    val dynamics: ChordDynamics = ChordDynamics.NORMAL,
) {
    val techniques: List<ChordTechnique>
        get() = listOfNotNull(change, voicing.takeIf { it != ChordVoicing.CLOSE }, pattern.takeIf { it != ChordPattern.BLOCK })

    /** 함께 들리는 멜로디에 따라 치는 음이 달라지는가. */
    val followsMelody: Boolean get() = change == ChordSubstitution.REHARMONIZATION

    operator fun plus(technique: ChordTechnique): ChordVariation = when (technique) {
        is ChordChange -> copy(change = technique)
        is ChordVoicing -> copy(voicing = technique)
        is ChordPattern -> copy(pattern = technique)
    }

    operator fun minus(technique: ChordTechnique): ChordVariation = when (technique) {
        change -> copy(change = null)
        voicing -> copy(voicing = ChordVoicing.CLOSE)
        pattern -> copy(pattern = ChordPattern.BLOCK)
        else -> this
    }
}
