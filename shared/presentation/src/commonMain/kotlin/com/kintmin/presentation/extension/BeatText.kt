package com.kintmin.presentation.extension

import kotlin.math.roundToInt

/** "4박", "0.5박". 셋으로 나눈 음의 길이는 끝없이 이어져 소수 둘째 자리에서 맺는다. */
fun beatLabelOf(beats: Double): String = "${((beats * 100).roundToInt() / 100.0).toString().removeSuffix(".0")}박"
