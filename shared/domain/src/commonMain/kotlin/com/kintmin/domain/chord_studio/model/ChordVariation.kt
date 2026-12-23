package com.kintmin.domain.chord_studio.model

/** 이은 화음에 겹쳐 쓰는 방법들. 바꾼 화음을 [pattern] 으로 친다. */
data class ChordVariation(
    val change: ChordChange? = null,
    val pattern: ChordPattern = ChordPattern.BLOCK,
    val tempo: ChordTempo = ChordTempo.MODERATE,
) {
    val techniques: List<ChordTechnique> get() = listOfNotNull(change, pattern.takeIf { it != ChordPattern.BLOCK })

    operator fun plus(technique: ChordTechnique): ChordVariation = when (technique) {
        is ChordChange -> copy(change = technique)
        is ChordPattern -> copy(pattern = technique)
    }

    operator fun minus(technique: ChordTechnique): ChordVariation = when (technique) {
        change -> copy(change = null)
        pattern -> copy(pattern = ChordPattern.BLOCK)
        else -> this
    }
}
