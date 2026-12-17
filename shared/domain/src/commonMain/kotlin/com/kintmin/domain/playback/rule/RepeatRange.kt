package com.kintmin.domain.playback.rule

import com.kintmin.domain.playback.model.RepeatRangeState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * A-B 구간반복 상태.
 *
 * 플레이어가 주는 기능이 아니라 앱이 직접 쓴 로직이다.
 */
class RepeatRange(private val timeSource: TimeSource = TimeSource.Monotonic) {

    private class StartPoint(val duration: Duration, val pressedAt: TimeMark)

    private var heldMediaId: String? = null

    private var startPoint: StartPoint? = null
    private var end: Duration? = null

    fun stateFor(playingMediaId: String?): RepeatRangeState {
        clearIfMediaChanged(playingMediaId)
        return RepeatRangeState(
            mediaId = heldMediaId,
            startDuration = startPoint?.duration,
            endDuration = end,
        )
    }

    fun update(playingMediaId: String, currentDuration: Duration) {
        clearIfMediaChanged(playingMediaId)

        val start = startPoint
        when {
            start == null -> {
                heldMediaId = playingMediaId
                startPoint = StartPoint(currentDuration, timeSource.markNow())
            }

            end == null -> {
                val isDoublePress = start.pressedAt.elapsedNow() < CANCEL_WINDOW
                if (isDoublePress || currentDuration <= start.duration) clear() else end = currentDuration
            }

            else -> clear()
        }
    }

    /** 구간 밖이면 옮겨 갈 시작점. 끝점을 넘었거나 시작점보다 앞이다. */
    fun returnTarget(playingMediaId: String, currentDuration: Duration): Duration? {
        clearIfMediaChanged(playingMediaId)

        val startDuration = startPoint?.duration ?: return null
        val endDuration = end ?: return null
        val isOutside = currentDuration >= endDuration || currentDuration < startDuration - SEEK_LANDING_MARGIN
        return startDuration.takeIf { isOutside }
    }

    fun clear() {
        heldMediaId = null
        startPoint = null
        end = null
    }

    /** 길이가 바뀌면 옛 길이 기준으로 잡아둔 구간은 더 이상 유효하지 않다. */
    fun clearIfHeldBy(mediaId: String) {
        if (heldMediaId == mediaId) clear()
    }

    private fun clearIfMediaChanged(playingMediaId: String?) {
        if (heldMediaId != null && heldMediaId != playingMediaId) clear()
    }

    companion object {
        /** 시작점을 찍고 이만큼 안에 다시 누르면 잘못 누른 것으로 본다. 재생 위치가 아니라 누른 시간으로 잰다. */
        private val CANCEL_WINDOW = 500.milliseconds

        /**
         * 시작점으로 옮겨도 플레이어가 그보다 조금 앞에 내려놓을 수 있다. 그 자리를 다시 옮기면 시작점에서
         * 옮기기만 되풀이한다. 이만큼 안쪽은 재생하면 곧 시작점에 닿는다.
         */
        private val SEEK_LANDING_MARGIN = 1.seconds
    }
}
