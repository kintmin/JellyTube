package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordEvidence
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.BassMotion
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint

internal val StartingPoint.label: String
    get() = when (this) {
        StartingPoint.THEME -> "테마부터"
        StartingPoint.CHORD -> "화음부터"
    }

internal val ChoosingWay.label: String
    get() = when (this) {
        ChoosingWay.CHORD -> "하나씩 추천"
        ChoosingWay.PHRASE -> "넷씩 추천"
        ChoosingWay.DIRECT -> "직접 고르기"
    }

internal val SoundDirection?.label: String
    get() = when (this) {
        null -> "알아서"
        SoundDirection.UP -> "위로"
        SoundDirection.DOWN -> "아래로"
    }

internal val SoundDirection.noRoomText: String
    get() = when (this) {
        SoundDirection.UP -> "여기서 더 높일 수 있는 화음이 없습니다."
        SoundDirection.DOWN -> "여기서 더 낮출 수 있는 화음이 없습니다."
    }

internal val BassMotion.label: String
    get() = when (this) {
        BassMotion.ROOT -> "근음만"
        BassMotion.SMOOTH -> "부드럽게 잇기"
    }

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

internal val ChordStyle.label: String
    get() = when (this) {
        ChordEra.BAROQUE -> "바로크"
        ChordEra.CLASSICAL -> "고전"
        ChordEra.ROMANTIC -> "낭만"
        ChordEra.IMPRESSIONIST -> "인상주의"
        ChordEra.MODERN -> "현대"
        ChordGenre.JAZZ -> "재즈"
        ChordGenre.BLUES -> "블루스"
        ChordGenre.POP -> "팝"
        ChordGenre.BALLAD -> "발라드"
        ChordGenre.ROCK -> "록"
        ChordGenre.SOUL -> "소울"
        ChordGenre.SCREEN -> "영화 음악"
    }

/** '긴장되는 화음' 처럼 느낌을 이어 부르는 말. */
internal fun chordsLabel(feeling: ChordFeeling?): String = listOfNotNull(feeling?.label, "화음").joinToString(" ")

/** 이 시대나 장르로 고른 변주가 어떤 것인지. */
internal val ChordStyle.description: String
    get() = when (this) {
        ChordEra.BAROQUE -> "1600년에서 1750년 무렵에 생겨났거나 유행한 변주입니다."
        ChordEra.CLASSICAL -> "1750년에서 1820년 무렵에 생겨났거나 유행한 변주입니다."
        ChordEra.ROMANTIC -> "1820년에서 1900년 무렵에 생겨났거나 유행한 변주입니다."
        ChordEra.IMPRESSIONIST -> "1890년에서 1920년 무렵에 생겨났거나 유행한 변주입니다."
        ChordEra.MODERN -> "1900년 이후에 생겨났거나 유행한 변주입니다."
        is ChordGenre -> "이 장르에서 흔히 쓰는 변주입니다."
    }

internal val ChordTempo.label: String
    get() = when (this) {
        ChordTempo.SLOW -> "느리게"
        ChordTempo.RELAXED -> "여유롭게"
        ChordTempo.MODERATE -> "보통"
        ChordTempo.FAST -> "빠르게"
        ChordTempo.VERY_FAST -> "아주 빠르게"
    }

internal val ChordDynamics.label: String
    get() = when (this) {
        ChordDynamics.SOFT -> "여리게"
        ChordDynamics.NORMAL -> "보통"
        ChordDynamics.LOUD -> "세게"
    }

internal val ChordEvidence.label: String
    get() = when (this) {
        ChordEvidence.STUDY -> "듣기 실험"
        ChordEvidence.STATISTICS -> "통계"
        ChordEvidence.LITERATURE -> "문헌"
        ChordEvidence.ANALYSIS -> "작품 분석"
        ChordEvidence.CONVENTION -> "관습"
        ChordEvidence.PROPOSAL -> "제안"
    }

internal val ChordEvidence.description: String
    get() = when (this) {
        ChordEvidence.STUDY -> "사람들이 화음 하나만 듣고 매긴 느낌입니다."
        ChordEvidence.STATISTICS -> "많은 곡의 화음을 센 연구입니다."
        ChordEvidence.LITERATURE -> "악보나 이론서, 백과사전으로 확인되는 사실입니다."
        ChordEvidence.ANALYSIS -> "영화나 오페라의 어떤 장면에 쓰였는지 살핀 연구입니다."
        ChordEvidence.CONVENTION -> "음악에서 흔히 쓰여 온 방식입니다."
        ChordEvidence.PROPOSAL -> "자료를 찾지 못해 이 앱에서 붙인 것입니다."
    }
