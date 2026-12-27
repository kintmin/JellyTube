package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyNote

/**
 * 화음을 칠 때 곡에서 따른 것. [holdTick] 은 화음을 그대로 칠 때 한 번에 누르고 있는 길이고, [melodyBottom] 은 곡에 있던 멜로디가
 * 머무는 가장 낮은 건반이다. 멜로디가 없었으면 null 이다. [melody] 는 그 멜로디로, 그것을 따라 달라지는 변주에만 있고 화음이 시작하는
 * 때부터 잰다.
 */
data class ChordSetting(
    val beatsPerBar: Int,
    val holdTick: Int,
    val melodyBottom: Int?,
    val melody: List<MelodyNote> = emptyList(),
)
