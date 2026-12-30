package com.kintmin.presentation.ui.ear_training.absolute_pitch

import com.kintmin.domain.ear_training.model.AbsolutePitchVerdict

internal const val ABSOLUTE_PITCH_NAME = "나는 절대 음감일까"

internal val AbsolutePitchVerdict.title: String
    get() = when (this) {
        AbsolutePitchVerdict.LIKELY -> "절대 음감일 가능성이 큽니다"
        AbsolutePitchVerdict.PARTIAL -> "음의 높이를 꽤 기억하는 귀입니다"
        AbsolutePitchVerdict.UNLIKELY -> "절대 음감은 아닌 것 같습니다"
    }

internal val AbsolutePitchVerdict.description: String
    get() = when (this) {
        AbsolutePitchVerdict.LIKELY -> "연구에 참여한 절대 음감인 사람들은 열에 여덟이나 아홉을 맞혔습니다."
        AbsolutePitchVerdict.PARTIAL -> "절대 음감이 아닌 사람들은 보통 열에 둘쯤 맞힙니다. 그보다 많이 맞혔습니다."
        AbsolutePitchVerdict.UNLIKELY -> "절대 음감은 드뭅니다. 음과 음 사이를 듣는 상대 음감은 연습으로 기를 수 있습니다."
    }

internal val AbsolutePitchUiState.scoreText: String
    get() = "${questions.size}문제 중 ${hitCount}개를 맞혔습니다." +
        if (nearMissCount > 0) " 반음 차이로 빗나간 것은 ${nearMissCount}개입니다." else ""
