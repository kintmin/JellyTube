package com.kintmin.presentation.ui.karaoke_pitch.view

import kotlin.math.ceil

/** 피아노롤의 세로축. [low]·[high] 는 범위를 옮기는 애니메이션 중에 소수가 된다. */
class PitchRollAxis(
    val low: Float,
    val high: Float,
    val heightPx: Float,
) {

    val rowHeight: Float get() = heightPx / (high - low + 1)

    /** [midi] 행의 위쪽 끝. */
    fun yOf(midi: Int): Float = (high - midi) * rowHeight

    fun midiAt(y: Float): Int = ceil(high - y / rowHeight).toInt()

    /** 손가락으로 고를 수 있는 행. 반쯤 잘린 맨 위·아래 행은 뺀다. */
    val visibleMidiRange: IntRange get() = ceil(low).toInt()..high.toInt()
}
