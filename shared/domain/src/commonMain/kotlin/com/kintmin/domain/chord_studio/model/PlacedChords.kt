package com.kintmin.domain.chord_studio.model

/**
 * 악보에 붙인 화음. [performance] 는 붙인 뒤의 악보 전체고, 베이스와 가락을 뺀 음표는 [layerIndex] 번 레이어의 [noteIndices] 다.
 * 그 레이어를 지운 화음을 다시 놓은 것이면 null 이다. [endTick] 은 마지막 음이 끝나는 마디의 끝이다.
 */
data class PlacedChords(
    val performance: ChordPerformance,
    val layerIndex: Int?,
    val noteIndices: IntRange,
    val endTick: Int,
)
