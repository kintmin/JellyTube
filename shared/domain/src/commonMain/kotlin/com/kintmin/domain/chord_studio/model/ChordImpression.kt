package com.kintmin.domain.chord_studio.model

/** 화음이 주는 느낌과 그 화음을 흔히 쓴 자리. [feelings] 의 첫 번째가 대표 느낌이다. */
data class ChordImpression(
    val feelings: List<ChordFeeling>,
    val eras: Set<ChordEra>,
    val evidence: ChordEvidence,
)
