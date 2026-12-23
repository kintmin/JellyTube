package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordEvidence
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern

internal val ChordFeeling?.label: String
    get() = when (this) {
        null -> "전체"
        ChordFeeling.BRIGHT -> "밝은"
        ChordFeeling.COZY -> "포근한"
        ChordFeeling.NOSTALGIC -> "그리운"
        ChordFeeling.SAD -> "슬픈"
        ChordFeeling.DREAMY -> "몽환적인"
        ChordFeeling.COOL -> "서늘한"
        ChordFeeling.GRAND -> "웅장한"
        ChordFeeling.TENSE -> "긴장되는"
        ChordFeeling.SCARY -> "무서운"
        ChordFeeling.STRANGE -> "낯선"
    }

internal val ChordEra?.label: String
    get() = when (this) {
        null -> "모든 시대"
        ChordEra.CLASSICAL_AND_ROMANTIC -> "고전과 낭만"
        ChordEra.EARLY_20TH_CENTURY -> "20세기 초"
        ChordEra.CONTEMPORARY -> "현대"
        ChordEra.JAZZ -> "재즈"
        ChordEra.POP_AND_ROCK -> "팝과 록"
        ChordEra.SCREEN -> "영화와 게임"
    }

internal val ChordPattern.label: String
    get() = when (this) {
        ChordPattern.BLOCK -> "한 번에"
        ChordPattern.ARPEGGIO -> "펼쳐서"
        ChordPattern.PULSE -> "두드려서"
        ChordPattern.WALTZ -> "왈츠로"
        ChordPattern.PHASE -> "어긋나게"
    }

internal val ChordEvidence.description: String
    get() = when (this) {
        ChordEvidence.STUDY -> "연구. 사람들이 화음 하나만 듣고 매긴 느낌입니다."
        ChordEvidence.CONVENTION -> "관습. 음악에서 흔히 쓰여 온 방식을 따랐습니다."
    }
