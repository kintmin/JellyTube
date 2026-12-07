package com.kintmin.presentation.animation

import androidx.compose.runtime.withFrameNanos

/** 켜 두고 보는 움직임이 화면을 바꾸는 간격. 느린 회전과 재생 위치는 60fps 로 그려도 달라 보이지 않는다. */
private const val STEP_NANOS = 1_000_000_000L / 30

/**
 * [onFrame] 을 초당 30번만 부른다. 인자는 시작한 뒤 흐른 시간(ms)이고, false 를 돌려주면 멈춘다.
 * 프레임 시각의 공통 격자가 바뀔 때만 부르고 첫 프레임은 기준만 잡는다 — 각자 세면 움직이는 것들이 서로 다른 프레임에
 * 바뀌어 화면은 매 프레임 다시 그려진다.
 */
suspend fun onSteppedFrames(onFrame: (elapsedMillis: Long) -> Boolean) {
    var start = -1L
    var lastStep = -1L
    while (true) {
        val keepGoing = withFrameNanos { frameNanos ->
            val step = frameNanos / STEP_NANOS
            if (step == lastStep) return@withFrameNanos true
            lastStep = step
            if (start < 0) {
                start = frameNanos
                return@withFrameNanos true
            }
            onFrame((frameNanos - start) / 1_000_000)
        }
        if (!keepGoing) return
    }
}
