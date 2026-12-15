package com.kintmin.domain.listening_mode.model

/** 감상모드 조작부 하나의 자리. 왼쪽 위 모서리와 너비를 화면 대비 비율로 둔다 — 높이는 내용이 정한다. */
data class ListeningModePanel(
    val x: Float,
    val y: Float,
    val width: Float,
)
