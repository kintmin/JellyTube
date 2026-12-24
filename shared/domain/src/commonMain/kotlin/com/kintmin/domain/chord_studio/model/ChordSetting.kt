package com.kintmin.domain.chord_studio.model

/**
 * 화음을 칠 때 곡에서 따른 것. [holdTick] 은 화음을 그대로 칠 때 한 번에 누르고 있는 길이고, [melodyBottom] 은 곡에 있던 멜로디가
 * 머무는 가장 낮은 건반이다. 멜로디가 없었으면 null 이다.
 */
data class ChordSetting(val beatsPerBar: Int, val holdTick: Int, val melodyBottom: Int?)
