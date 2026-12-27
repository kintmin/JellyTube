package com.kintmin.presentation.ui.ear_training

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.ui.ear_training.common.tonicName

internal const val RELATIVE_PITCH_NAME = "상대 음감"
internal const val INTERVAL_TEST_NAME = "음정"
internal const val CHORD_LISTENING_NAME = "화음 듣기"
internal const val CHORD_KIND_TEST_NAME = "화음 종류"
internal const val CADENCE_TEST_NAME = "끝맺음"
internal const val BASS_LINE_TEST_NAME = "베이스 라인"
internal const val PROGRESSION_TEST_NAME = "화음 진행"
internal const val MELODY_CHORD_TEST_NAME = "화음 위 멜로디"
internal const val MELODY_LISTENING_NAME = "멜로디 듣기"
internal const val MELODY_VARIATION_TEST_NAME = "멜로디 변형"
internal const val MELODY_DICTATION_TEST_NAME = "멜로디 받아쓰기"
internal const val RHYTHM_LISTENING_NAME = "리듬 듣기"
internal const val METER_TEST_NAME = "박자 종류"

internal val EarTestLevel.label: String
    get() = when (this) {
        EarTestLevel.BEGINNER -> "초급"
        EarTestLevel.INTERMEDIATE -> "중급"
        EarTestLevel.ADVANCED -> "고급"
    }

internal val RhythmTest.label: String
    get() = when (this) {
        RhythmTest.DRUMS -> "리듬 받아쓰기"
        RhythmTest.MELODY -> "멜로디 리듬 받아쓰기"
    }

internal val RhythmTest.summary: String
    get() = when (this) {
        RhythmTest.DRUMS -> "드럼 한 마디를 듣고 소리가 난 칸을 채웁니다"
        RhythmTest.MELODY -> "멜로디 한 마디를 듣고 음이 시작한 칸을 채웁니다"
    }

internal val PitchTest.senseName: String get() = if (isRelative) RELATIVE_PITCH_NAME else "절대 음감"

internal val PitchTest.amountName: String get() = if (isChord) "화음" else "한 음"

internal val PitchTest.summary: String
    get() = when (this) {
        PitchTest.ABSOLUTE_NOTE -> "음 하나를 듣고 바로 맞힙니다"
        PitchTest.ABSOLUTE_CHORD -> "함께 울리는 음 ${noteCount}개를 모두 맞힙니다"
        PitchTest.RELATIVE_NOTE -> "기준이 되는 음을 듣고, 이어지는 음의 계이름을 맞힙니다"
        PitchTest.RELATIVE_CHORD -> "기준이 되는 음을 듣고, 함께 울리는 음 ${noteCount}개의 계이름을 모두 맞힙니다"
    }

/** 시작하기 전에 알아야 풀 수 있는 것. */
internal fun PitchTest.guideIn(tonality: Tonality): String =
    if (isRelative) "$summary.\n${tonality.keyboardGuide}" else "$summary.\n높은 도와 낮은 도는 가리지 않습니다."

/** 으뜸음을 듣고 건반에서 계이름을 고르는 법. */
internal val Tonality.keyboardGuide: String
    get() = tonicGuide +
        if (this == Tonality.MINOR) "\n단조의 으뜸음은 라입니다. 솔은 그대로도, 반음 올린 솔♯으로도 나옵니다." else ""

/** 문제마다 높이가 다른 으뜸음을 건반의 한 자리에 두고 듣는 법. */
internal val Tonality.tonicGuide: String
    get() = "${tonicName}의 높이는 문제마다 바뀝니다. 건반의 ${tonicName}를 방금 들은 ${tonicName}로 생각하고 고르세요."
