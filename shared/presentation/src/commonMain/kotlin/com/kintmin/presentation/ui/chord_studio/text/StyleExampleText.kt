package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordStyle

/** 이 시대나 장르의 한 소절이 어떤 화음을 어떻게 이어 치는지. */
internal val ChordStyle.exampleDescription: String
    get() = when (this) {
        ChordEra.BAROQUE -> "3화음과 속7화음을 거쳐 제자리로 돌아오고, 한 모양으로 펼칩니다."
        ChordEra.CLASSICAL -> "장3화음과 속7화음을 4도, 5도, 1도로 잇고, 알베르티 베이스로 칩니다."
        ChordEra.ROMANTIC -> "단3화음과 속9화음까지 멀리 건너뛰고, 녹턴 반주로 넓게 흐릅니다."
        ChordEra.IMPRESSIONIST -> "풀지 않는 속9화음을 모양 그대로 미끄러뜨리며 오르내립니다."
        ChordEra.MODERN -> "봄의 제전 화음을 거의 움직이지 않고, 센 박을 어긋나게 두드립니다."
        ChordGenre.JAZZ -> "9화음과 13화음을 2도, 5도, 1도로 잇고, 찰스턴 리듬 아래로 베이스가 걸어갑니다."
        ChordGenre.BLUES -> "속7화음만으로 1도, 4도, 1도, 5도를 잇고, 느린 스윙으로 칩니다."
        ChordGenre.POP -> "장3화음과 단3화음을 1도, 5도, 6도, 4도로 잇고, 3-3-2 리듬으로 칩니다."
        ChordGenre.BALLAD -> "애드나인과 서스포, 장7화음을 1도, 5도, 6도, 4도로 잇고, 천천히 오르내립니다."
        ChordGenre.ROCK -> "3도를 뺀 파워 코드로 반음 내린 7도까지 내려갔다 돌아오고, 빠르게 두드립니다."
        ChordGenre.SOUL -> "단9화음과 13화음으로 도리아의 1도와 4도를 오가고, 엇박으로 칩니다."
        ChordGenre.SCREEN -> "9도를 더한 단3화음을 먼 조로 건너뛰고, 같은 모양을 되풀이합니다."
    }
