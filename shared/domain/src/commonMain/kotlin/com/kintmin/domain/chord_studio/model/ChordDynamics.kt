package com.kintmin.domain.chord_studio.model

/**
 * 곡 전체를 얼마나 세게 치는가. 음마다 정한 세기에 [velocityScale] 을 곱해, 센 음과 여린 음의 차이는 남긴다.
 * 피아노는 세기에 따라 크기가 크게 달라져, 더 벌리면 어떤 테마는 묻히고 어떤 테마는 튄다.
 */
enum class ChordDynamics(val velocityScale: Float) {
    SOFT(0.95f),
    NORMAL(1f),
    LOUD(1.05f),
}
