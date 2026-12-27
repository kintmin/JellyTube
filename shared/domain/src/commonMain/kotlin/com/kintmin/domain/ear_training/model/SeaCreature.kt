package com.kintmin.domain.ear_training.model

/** 맞힌 만큼 자라며 차례로 만나는 바다 생물. 자란 길이가 [metAtMillimeters] 에 닿으면 만난다. */
enum class SeaCreature(val sea: Sea, val metAtMillimeters: Int) {
    COPEPOD(Sea.SHALLOW, 5),
    SNAPPING_SHRIMP(Sea.SHALLOW, 50),
    YOUNG_OCTOPUS(Sea.SHALLOW, 100),
    SPINY_LOBSTER(Sea.COAST, 250),
    MIDSHIPMAN(Sea.COAST, 400),
    BROWN_CROAKER(Sea.COAST, 800),
    SEA_LION(Sea.OPEN, 2_000),
    BOTTLENOSE_DOLPHIN(Sea.OPEN, 3_000),
    ORCA(Sea.OPEN, 7_000),
    HUMPBACK_WHALE(Sea.DEEP, 12_000),
    SPERM_WHALE(Sea.DEEP, 16_000),
    BLUE_WHALE(Sea.DEEP, 24_000),
}
