package com.kintmin.presentation.repeat_range

import com.kintmin.presentation.port.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * **화면이 아니라 앱에 하나만 있어야 한다.** 화면 폴링에 매달면 플레이어 화면을 닫거나 기기 화면이
 * 꺼지는 순간 끝점을 지나쳐 흘러간다.
 *
 * **[scope] 는 메인 디스패처여야 한다.** 재생 포트 구현이 양 플랫폼 모두 메인 스레드 전용이다.
 */
class RepeatRangeRunner(
    private val playbackController: PlaybackController,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {

    private var job: Job? = null

    /** 구간 버튼을 누른 뒤 부른다. 구간이 풀릴 때까지 끝점을 지키고, 곡이 바뀌면 그 자리에서 푼다. */
    fun watch() {
        if (job?.isActive == true) return
        job = scope.launch {
            // 상태를 읽는 것이 곡이 바뀌었는지 보는 일이다. 바뀌었으면 여기서 풀려 돌기를 멈춘다.
            while (playbackController.repeatRangeState.startDuration != null) {
                playbackController.repeatRangeIfNeeded()
                delay(CHECK_INTERVAL)
            }
        }
    }

    companion object {
        /** 끝점을 지나 더 들리는 길이의 상한이다. */
        private val CHECK_INTERVAL = 50.milliseconds
    }
}
