package com.kintmin.domain.listening_mode.model

/**
 * 감상모드 표지가 놓인 모양. [zoom] 1 이 비율을 지킨 채 화면을 꽉 채우는 크기이고,
 * [centerX]·[centerY] 는 화면 가운데에 올 표지 위의 점(0~1)이다.
 */
data class ListeningModeCover(
    val zoom: Float,
    val centerX: Float,
    val centerY: Float,
)
