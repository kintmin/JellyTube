package com.kintmin.domain.audio_play_setting

import com.kintmin.domain.audio_play_setting.model.RepeatRangeState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * A-B 구간반복 상태.
 *
 * 플레이어가 주는 기능이 아니라 앱이 직접 쓴 로직이다.
 */
class RepeatRange(private val timeSource: TimeSource = TimeSource.Monotonic) {

    private var heldMediaId: String? = null

    private var start: Duration? = null
    private var startPressedAt: TimeMark? = null
    private var end: Duration? = null

    fun stateFor(playingMediaId: String?): RepeatRangeState {
        clearIfMediaChanged(playingMediaId)
        return RepeatRangeState(mediaId = heldMediaId, startDuration = start, endDuration = end)
    }

    fun update(playingMediaId: String, currentDuration: Duration) {
        clearIfMediaChanged(playingMediaId)

        when {
            start == null -> {
                heldMediaId = playingMediaId
                start = currentDuration
                startPressedAt = timeSource.markNow()
            }

            end == null -> {
                val startDuration = start ?: return
                val isDoublePress = startPressedAt?.let { it.elapsedNow() < CANCEL_WINDOW } ?: false
                if (isDoublePress || currentDuration <= startDuration) clear() else end = currentDuration
            }

            else -> clear()
        }
    }

    /** 끝점을 넘었으면 돌아갈 시작점. */
    fun rewindTarget(playingMediaId: String, currentDuration: Duration): Duration? {
        clearIfMediaChanged(playingMediaId)

        val startDuration = start ?: return null
        val endDuration = end ?: return null
        return startDuration.takeIf { currentDuration >= endDuration }
    }

    fun clear() {
        heldMediaId = null
        start = null
        startPressedAt = null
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
    }
}
