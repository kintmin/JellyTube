package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerInputScope
import com.kintmin.presentation.ui.custom_ui.timeline.TimelineViewportState
import com.kintmin.presentation.ui.custom_ui.timeline.panAndZoom

/**
 * 짧게 누르면 그 시각으로 옮기고, 끌면 화면 이동, 두 손가락이면 확대/축소한다.
 * 음원 편집 화면과 같은 손맛을 내려고 같은 이동·확대 처리를 쓴다.
 */
internal suspend fun PointerInputScope.karaokePitchRollGestures(
    viewport: TimelineViewportState,
    onTap: (ms: Long) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown()
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            when {
                event.changes.count { it.pressed } >= 2 ||
                    change != null && (change.position - down.position).getDistance() > viewConfiguration.touchSlop -> {
                    panAndZoom(viewport)
                    return@awaitEachGesture
                }

                change == null || !change.pressed -> {
                    onTap(viewport.msAt(down.position.x))
                    return@awaitEachGesture
                }
            }
        }
    }
}
