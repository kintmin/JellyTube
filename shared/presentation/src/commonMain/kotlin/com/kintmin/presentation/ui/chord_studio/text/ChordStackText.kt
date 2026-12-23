package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.musictheory.ChordStack

internal val ChordStack.title: String
    get() = when (this) {
        ChordStack.THIRDS -> "3도로 쌓은 화음"
        ChordStack.FOURTHS_AND_FIFTHS -> "4도나 5도로 쌓은 화음"
        ChordStack.SECONDS -> "2도로 뭉친 화음"
        ChordStack.LAYERS -> "서로 다른 것을 겹친 화음"
    }

internal val ChordStack.description: String
    get() = when (this) {
        ChordStack.THIRDS -> "우리가 아는 화음은 대부분 여기에 있습니다. 한 칸씩 더 쌓으면 7, 9, 11, 13이 붙습니다."
        ChordStack.FOURTHS_AND_FIFTHS ->
            "4도나 5도로 쌓으면 밝고 어두움을 가르는 3도가 잘 드러나지 않습니다. 재즈와 20세기 음악이 즐겨 쓴 쌓기입니다."
        ChordStack.SECONDS ->
            "이웃한 음을 한꺼번에 치는 톤 클러스터입니다. 어떤 이웃을 고르고 얼마나 벌리느냐에 따라 전혀 다르게 들립니다."
        ChordStack.LAYERS -> "익숙한 재료도 겹치면 낯설어집니다. 20세기 초 작곡가들이 연 길입니다."
    }
