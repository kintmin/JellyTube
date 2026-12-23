package com.kintmin.presentation.component.audio_timeline

import com.kintmin.domain.audio_edit.model.AudioEditTimeline

/** 기준선이 달라붙는 자리. 0초는 손가락으로 정확히 닿기 어렵다. */
internal fun AudioEditTimeline.baselineSnapTargetsMs(): List<Long> = buildList {
    add(0L)
    // 묶음 안쪽은 점선으로 보이는 이음매에만 붙는다. 거기서 자르면 병합이 풀린다.
    groupRanges.forEach { group ->
        add(clips[group.first].positionMs)
        add(clips[group.last].positionEndMs)
    }
    addAll(seamPositionsMs)
    add(endMs)
}

/** 끝 표시가 달라붙는 자리. 소리가 끝나는 곳이다. */
internal fun AudioEditTimeline.endSnapTargetsMs(): List<Long> = listOfNotNull(clips.maxOfOrNull { it.positionEndMs })

/** 최대 확대(화면 폭 1초)에서도 칸이 충분하고, 1시간짜리 음원도 7만 칸 정도라 가볍다. */
private const val WAVEFORM_BUCKET_MS = 50L
private const val MIN_WAVEFORM_BUCKET_COUNT = 400L
private const val MAX_WAVEFORM_BUCKET_COUNT = 100_000L

/** 파형을 읽을 칸 수. 그릴 때 화면 폭에 맞춰 묶는다. */
internal fun waveformBucketCount(durationMs: Long): Int =
    (durationMs / WAVEFORM_BUCKET_MS).coerceIn(MIN_WAVEFORM_BUCKET_COUNT, MAX_WAVEFORM_BUCKET_COUNT).toInt()
