package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.presentation.extension.ChordText

internal val ChordVoicing.text: ChordText
    get() = when (this) {
        ChordVoicing.CLOSE -> ChordText(
            name = "모아 놓기",
            term = "클로즈 보이싱",
            reason = "베이스 위에 나머지를 촘촘히 모읍니다.",
        )
        ChordVoicing.OPEN -> ChordText(
            name = "벌려 놓기",
            term = "오픈 보이싱",
            reason = "가운데 음 사이를 5도쯤으로 벌려 시원하게 울립니다.",
        )
        ChordVoicing.SHELL -> ChordText(
            name = "핵심만 남기기",
            term = "셸 보이싱",
            reason = "가운데에는 화음의 성격을 정하는 3도와 7도만 남깁니다.",
        )
        ChordVoicing.WIDE -> ChordText(
            name = "넓게 띄우기",
            term = "1-5-10 보이싱",
            reason = "3도를 한 옥타브 올려 1도, 5도, 10도로 벌립니다. 낮은 데서도 뭉개지지 않습니다.",
        )
        ChordVoicing.THICK -> ChordText(
            name = "두껍게 겹치기",
            term = "옥타브 중복",
            reason = "베이스와 맨 윗소리를 한 옥타브 겹쳐 웅장하게 만듭니다.",
        )
        ChordVoicing.FOURTHS -> ChordText(
            name = "4도로 띄우기",
            term = "쿼탈 보이싱",
            reason = "가운데 음을 4도 간격으로 놓아 붕 뜬 소리를 냅니다. 모자란 음은 음계에서 빌립니다.",
        )
        ChordVoicing.CLUSTER -> ChordText(
            name = "이웃한 음 붙이기",
            term = "클러스터 보이싱",
            reason = "가운데 음을 바로 옆 음끼리 붙여 은은하게 부딪치게 합니다. 모자란 음은 음계에서 빌립니다.",
        )
    }
