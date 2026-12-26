package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.presentation.extension.ChordText

internal val ChordBassLine.text: ChordText
    get() = when (this) {
        ChordBassLine.ROOT_AND_FIFTH -> ChordText(
            name = "두 음을 번갈아 딛기",
            term = "근음과 5도, 얼터네이트 베이스",
            reason = "센박마다 화음의 근음과 5도를 번갈아 짚습니다.",
        )
        ChordBassLine.TENTHS -> ChordText(
            name = "넓게 펼쳐 오르기",
            term = "1-5-8-10 아르페지오",
            reason = "1도, 5도, 8도, 10도를 차례로 짚어 올라갑니다. 낮은 데서는 음 사이를 벌려야 뭉개지지 않습니다.",
        )
        ChordBassLine.WALKING -> ChordText(
            name = "다음 화음으로 걸어가기",
            term = "워킹 베이스",
            reason = "박마다 한 음씩 짚으며, 다음 화음의 바로 옆까지 걸어가 넘어갑니다.",
        )
    }
