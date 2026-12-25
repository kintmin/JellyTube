package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.musictheory.Scale
import com.kintmin.presentation.extension.ChordText

/** 이은 화음을 그 음계로 옮기는 변주를 부르는 말. */
internal val Scale.text: ChordText
    get() = when (this) {
        Scale.IONIAN -> ChordText(
            name = "밝게 물들이기",
            term = "장조, 이오니아 선법",
            reason = "모든 음을 장음계로 옮깁니다.",
        )
        Scale.DORIAN -> ChordText(
            name = "옛 노래처럼 물들이기",
            term = "도리아 선법",
            reason = "단음계에서 여섯째 음만 반음 올려 덜 어둡습니다.",
        )
        Scale.PHRYGIAN -> ChordText(
            name = "스페인처럼 물들이기",
            term = "프리지아 선법",
            reason = "단음계에서 둘째 음을 반음 내려 으뜸음을 바짝 조입니다.",
        )
        Scale.LYDIAN -> ChordText(
            name = "떠 있게 물들이기",
            term = "리디아 선법",
            reason = "장음계에서 넷째 음을 반음 올려 붕 뜹니다.",
        )
        Scale.MIXOLYDIAN -> ChordText(
            name = "로큰롤처럼 물들이기",
            term = "믹솔리디아 선법",
            reason = "장음계에서 일곱째 음을 반음 내려 느긋합니다.",
        )
        Scale.AEOLIAN -> ChordText(
            name = "어둡게 물들이기",
            term = "단조, 에올리아 선법",
            reason = "모든 음을 자연단음계로 옮깁니다.",
        )
        Scale.LOCRIAN -> ChordText(
            name = "불안하게 물들이기",
            term = "로크리아 선법",
            reason = "다섯째 음까지 반음 내려 으뜸화음마저 흔들립니다.",
        )
        Scale.HARMONIC_MINOR -> ChordText(
            name = "옛 단조로 물들이기",
            term = "화성단음계",
            reason = "단음계의 일곱째 음을 반음 올려 끝맺는 힘을 줍니다.",
        )
        Scale.MELODIC_MINOR -> ChordText(
            name = "매끄러운 단조로 물들이기",
            term = "가락단음계",
            reason = "단음계의 여섯째와 일곱째 음을 함께 올려 가락이 매끄럽게 올라갑니다.",
        )
        Scale.PENTATONIC -> ChordText(
            name = "다섯 음만 남기기",
            term = "5음 음계",
            reason = "반음이 부딪치지 않는 다섯 음으로 옮깁니다.",
        )
        Scale.BLUES -> ChordText(
            name = "블루스처럼 물들이기",
            term = "블루스 음계",
            reason = "단조의 다섯 음에 반음 내린 5도를 더한 음계로 옮깁니다.",
        )
        Scale.WHOLE_TONE -> ChordText(
            name = "물안개처럼 물들이기",
            term = "온음음계",
            reason = "간격이 모두 같은 여섯 음으로 옮겨 중심이 흐려집니다.",
        )
        Scale.OCTATONIC -> ChordText(
            name = "으스스하게 물들이기",
            term = "8음음계",
            reason = "반음과 온음이 번갈아 나오는 여덟 음으로 옮깁니다.",
        )
    }
