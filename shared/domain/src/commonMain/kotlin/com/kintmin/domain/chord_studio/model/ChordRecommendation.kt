package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.ChordKind

/** [isEraIgnored] 는 고른 느낌과 시대에 모두 맞는 화음이 없어 느낌만 보고 골랐다는 뜻이다. */
data class ChordRecommendation(val chords: List<ChordKind>, val isEraIgnored: Boolean)
