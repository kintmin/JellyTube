package com.kintmin.presentation.ui.ear_training.cadence_test

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.ui.ear_training.common.exampleKeyName
import com.kintmin.presentation.ui.ear_training.common.textIn

internal val Cadence.term: String
    get() = when (this) {
        Cadence.AUTHENTIC -> "바른마침"
        Cadence.HALF -> "반마침"
        Cadence.DECEPTIVE -> "거짓마침"
        Cadence.PLAGAL -> "벗어난마침"
    }

internal val Cadence.feeling: String
    get() = when (this) {
        Cadence.AUTHENTIC -> "완전히 끝난다"
        Cadence.HALF -> "더 이어질 것 같다"
        Cadence.DECEPTIVE -> "끝날 듯 비껴간다"
        Cadence.PLAGAL -> "부드럽게 끝난다"
    }

/** 그 끝맺음을 알아듣는 단서. */
internal fun Cadence.clueIn(tonality: Tonality): String = when (tonality) {
    Tonality.MAJOR -> when (this) {
        Cadence.AUTHENTIC -> "베이스가 솔에서 도로 돌아와 끝납니다."
        Cadence.HALF -> "베이스가 솔에서 멈춥니다. 도로 돌아가지 않아 뒤가 남은 느낌이 듭니다."
        Cadence.DECEPTIVE -> "베이스가 솔에서 도로 가지 않고 라로 올라갑니다."
        Cadence.PLAGAL -> "베이스가 솔을 거치지 않고 파에서 도로 돌아와 끝납니다."
    }

    Tonality.MINOR -> when (this) {
        Cadence.AUTHENTIC -> "베이스가 미에서 라로 돌아와 끝납니다."
        Cadence.HALF -> "베이스가 미에서 멈춥니다. 라로 돌아가지 않아 뒤가 남은 느낌이 듭니다."
        Cadence.DECEPTIVE -> "베이스가 미에서 라로 가지 않고 파로 올라갑니다."
        Cadence.PLAGAL -> "베이스가 미를 거치지 않고 레에서 라로 돌아와 끝납니다."
    }
}

/** 끝맺음을 가른 화음들. [isSpoken] 이면 화면 낭독기가 읽을 글이다. */
internal fun List<ProgressionChord>.endingText(tonality: Tonality, isSpoken: Boolean): String {
    val texts = map { it.textIn(tonality) }
    return if (isSpoken) {
        "${texts.joinToString(" 다음 ") { it.spoken }}, ${tonality.exampleKeyName}라면 ${texts.joinToString(" 다음 ") { it.detail }}"
    } else {
        "${texts.joinToString(" → ") { it.name }} (${tonality.exampleKeyName}라면 ${texts.joinToString(" → ") { it.detail }})"
    }
}
