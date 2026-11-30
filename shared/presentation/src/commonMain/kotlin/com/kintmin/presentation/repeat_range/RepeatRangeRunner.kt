package com.kintmin.presentation.repeat_range

import com.kintmin.presentation.port.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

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
        // 느린 주기로 자고 있던 것이 새 구간을 늦게 집지 않도록, 누를 때마다 처음부터 돈다.
        job?.cancel()
        job = scope.launch {
            while (true) {
                val state = playbackController.repeatRangeState
                when {
                    // 상태를 읽는 것이 곡이 바뀌었는지 보는 일이다. 바뀌었으면 여기서 풀려 돌기를 멈춘다.
                    state.startDuration == null -> return@launch
                    state.endDuration == null -> delay(MEDIA_WATCH_INTERVAL)
                    else -> {
                        playbackController.repeatRangeIfNeeded()
                        delay(if (playbackController.isPlaying) CHECK_INTERVAL else PAUSED_CHECK_INTERVAL)
                    }
                }
            }
        }
    }

    companion object {
        /** 끝점을 지나 더 들리는 길이의 상한이다. */
        private val CHECK_INTERVAL = 50.milliseconds

        /**
         * 멈춘 동안은 위치가 변하지 않아 물어도 헛일이다. 그래도 다시 누른 것을 이만큼 안에 알아채야
         * 끝점을 지나쳐 더 들리지 않는다.
         */
        private val PAUSED_CHECK_INTERVAL = 200.milliseconds

        /**
         * 끝점이 없는 동안은 되돌릴 자리가 없어 이만큼 느리게 돈다. 그래도 멈추지는 않는다 — 곡이
         * 바뀐 것을 아무도 읽지 않으면 같은 곡으로 돌아올 때 시작점이 되살아난다.
         */
        private val MEDIA_WATCH_INTERVAL = 1.seconds
    }
}
