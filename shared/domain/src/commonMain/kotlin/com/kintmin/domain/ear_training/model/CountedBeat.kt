package com.kintmin.domain.ear_training.model

/** 풀이가 울리는 동안 화면에 세어 보일 수. [number] 는 마디마다 1부터 센다. */
data class CountedBeat(val startTick: Int, val meter: Meter, val number: Int) {
    val isStrong: Boolean get() = number in meter.strongCounts
}
