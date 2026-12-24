package com.kintmin.domain.ear_training.model

/** [cell] 번째 칸에서 울리는 [drum]. 칸은 0부터 센다. */
data class RhythmHit(val drum: RhythmDrum, val cell: Int)
