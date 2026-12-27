package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.math.roundToInt

/** 두드린 간격으로 빠르기를 잰다. */
class TapTempo {

    private val tapsMs = ArrayDeque<Long>()

    /** 두 번째부터 최근 간격들의 평균을 돌려준다. 오래 쉬었다 두드리면 처음부터 다시 잰다. */
    fun tap(atMs: Long): Int? {
        if (tapsMs.isNotEmpty() && atMs - tapsMs.last() > RESET_AFTER_MS) tapsMs.clear()
        tapsMs.addLast(atMs)
        if (tapsMs.size > MAX_TAP_COUNT) tapsMs.removeFirst()
        if (tapsMs.size < 2) return null
        return (60_000.0 * (tapsMs.size - 1) / (tapsMs.last() - tapsMs.first())).roundToInt().coerceIn(MelodyScore.BPM_RANGE)
    }

    private companion object {
        /** 가장 느린 빠르기의 한 박보다 길어야 한다. */
        const val RESET_AFTER_MS = 2_000L
        const val MAX_TAP_COUNT = 8
    }
}
