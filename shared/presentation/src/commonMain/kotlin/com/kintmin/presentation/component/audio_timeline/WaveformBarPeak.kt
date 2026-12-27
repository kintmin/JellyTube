package com.kintmin.presentation.component.audio_timeline

import com.kintmin.domain.audio_edit.model.AudioWaveform

/**
 * 원본 [fromSourceMs]~[toSourceMs]에 해당하는 칸들의 최대 진폭.
 * 그 구간이 아직 하나도 읽히지 않았으면 [AudioWaveform.NOT_READ]다.
 *
 * 나눠 읽으면 읽은 칸과 아직 안 읽은 칸이 섞여 들어온다. 안 읽은 칸은 음수라 최대를 고르는
 * 것만으로 걸러진다 — 하나라도 읽혔으면 그 값이, 전부 안 읽혔으면 음수가 남는다.
 */
internal fun List<Int>.waveformBarPeak(
    fromSourceMs: Long,
    toSourceMs: Long,
    originDurationMs: Long,
): Int {
    val fromIndex = (fromSourceMs.coerceIn(0, originDurationMs) * size / originDurationMs).toInt()
        .coerceIn(0, lastIndex)
    val toIndex = (toSourceMs.coerceIn(0, originDurationMs) * size / originDurationMs).toInt()
        .coerceIn(fromIndex + 1, size)

    var peak = AudioWaveform.NOT_READ
    for (bucketIndex in fromIndex until toIndex) {
        if (this[bucketIndex] > peak) peak = this[bucketIndex]
    }
    return peak
}
