package com.kintmin.presentation.playback_queue

import com.kintmin.domain.audio_media.usecase.RecordAudioAvailabilityUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 재생기가 원본을 열지 못한 곡을 끊긴 곡으로 적고, 다음 곡으로 넘길지 정한다.
 * 큐를 한 바퀴 돌도록 하나도 열리지 않으면 멈춘다 — 그대로 두면 끝없이 넘긴다.
 */
class UnavailableAudioRecorder(
    private val recordAudioAvailabilityUseCase: RecordAudioAvailabilityUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    private var consecutiveMissingCount = 0

    /** 다음 곡으로 넘겨야 하면 true. */
    fun onSourceMissing(audioMediaId: Int?, queueSize: Int): Boolean {
        consecutiveMissingCount++
        audioMediaId?.let { scope.launch { recordAudioAvailabilityUseCase(it, isAvailable = false) } }
        val shouldSkip = consecutiveMissingCount < queueSize
        if (!shouldSkip) consecutiveMissingCount = 0
        return shouldSkip
    }

    fun onReady(audioMediaId: Int?) {
        consecutiveMissingCount = 0
        audioMediaId?.let { scope.launch { recordAudioAvailabilityUseCase(it, isAvailable = true) } }
    }
}
