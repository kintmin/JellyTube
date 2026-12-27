package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.presentation.extension.ChordText

/** 다음 화음 앞 한 곳에만 놓을 때 부르는 말. */
internal val ChordSubstitution.approachText: ChordText
    get() = when (this) {
        ChordSubstitution.TRITONE_SUBSTITUTE -> text.copy(reason = "다음 화음보다 반음 위에 서서, 베이스가 반음 내려앉으며 풀립니다. 재즈가 즐겨 씁니다.")
        else -> text.copy(reason = "다음 화음보다 5도 위에 서서, 베이스가 5도를 내려가며 풀립니다.")
    }

internal val ChordSubstitution.text: ChordText
    get() = when (this) {
        ChordSubstitution.SECONDARY_DOMINANT -> ChordText(
            name = "다음 화음을 불러오기",
            term = "부속 딸림화음",
            reason = "다음 화음의 딸림7화음을 사이에 끼웁니다.",
        )
        ChordSubstitution.TRITONE_SUBSTITUTE -> ChordText(
            name = "반음 위에서 미끄러져 들어가기",
            term = "트라이톤 대리",
            reason = "다음 화음보다 반음 높은 속7화음을 사이에 끼웁니다.",
        )
        ChordSubstitution.REHARMONIZATION -> ChordText(
            name = "가락은 두고 화음 바꾸기",
            term = "리하모니제이션",
            reason = "멜로디는 그대로 두고 그 음에 어울리는 다른 화음으로 갈아 끼웁니다. 멜로디가 없으면 맨 윗소리를 그대로 둡니다.",
        )
        ChordSubstitution.EXTENSION -> ChordText(
            name = "3도를 더 쌓기",
            term = "확장 화음, 9화음",
            reason = "화음 위로 3도를 두 번 더 쌓아 풍성하게 만듭니다.",
        )
        ChordSubstitution.CHROMATIC_SLIDE -> ChordText(
            name = "반음으로 미끄러지기",
            term = "반음계",
            reason = "다음 화음까지 모든 음이 반음씩 옮겨 갑니다.",
        )
        ChordSubstitution.PLANING -> ChordText(
            name = "모양 그대로 옮기기",
            term = "평행 이동",
            reason = "첫 화음의 모양을 바꾸지 않고 저음을 따라 옮깁니다.",
        )
        ChordSubstitution.QUARTAL -> ChordText(
            name = "4도로 다시 쌓기",
            term = "4도 화성",
            reason = "같은 저음 위에 완전4도만 쌓습니다.",
        )
        ChordSubstitution.QUINTAL -> ChordText(
            name = "5도로 다시 쌓기",
            term = "5도 화성",
            reason = "같은 저음 위에 완전5도만 쌓습니다.",
        )
        ChordSubstitution.CLUSTER -> ChordText(
            name = "2도로 뭉치기",
            term = "톤 클러스터",
            reason = "화음의 꼭대기 음 아래를 이웃한 음으로 채웁니다.",
        )
        ChordSubstitution.POLYTONAL -> ChordText(
            name = "두 조를 겹치기",
            term = "복조성",
            reason = "아래는 제자리에 두고 위만 트라이톤 떨어진 조로 옮깁니다.",
        )
        ChordSubstitution.ATONAL -> ChordText(
            name = "중심 지우기",
            term = "무조, 음집합 0 1 6",
            reason = "반음과 트라이톤이 두드러지는 세 음만 남깁니다.",
        )
    }
