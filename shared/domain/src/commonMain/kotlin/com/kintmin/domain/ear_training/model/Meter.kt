package com.kintmin.domain.ear_training.model

/**
 * 가려 들을 박자. 한 마디를 [countsPerBar] 까지 세고, 하나를 세는 동안 8분음표가 [eighthsPerCount] 개 지나간다.
 * [strongCounts] 는 그 가운데 센 자리다.
 */
enum class Meter(val countsPerBar: Int, val eighthsPerCount: Int, val strongCounts: List<Int>) {
    FOUR(countsPerBar = 4, eighthsPerCount = 2, strongCounts = listOf(1)),
    THREE(countsPerBar = 3, eighthsPerCount = 2, strongCounts = listOf(1)),
    SIX_EIGHT(countsPerBar = 6, eighthsPerCount = 1, strongCounts = listOf(1, 4)),
    ;

    val eighthsPerBar: Int get() = countsPerBar * eighthsPerCount
}
