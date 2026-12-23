package com.kintmin.presentation.component.audio_timeline

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputScope
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.presentation.gesture.timeline.EDGE_TOUCH_RADIUS
import com.kintmin.presentation.gesture.timeline.TimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.edgeTouchRadiusPx
import com.kintmin.presentation.gesture.timeline.panAndZoom
import com.kintmin.presentation.gesture.timeline.trackTimelineGrab
import kotlin.math.abs

/** 손가락을 내린 뒤 어떤 제스처인지 갈린 결과. */
private sealed interface WaveformGesture {
    data object Tap : WaveformGesture
    data class Move(val isSideways: Boolean) : WaveformGesture
    data object LongPress : WaveformGesture
}

/**
 * 파형 영역 제스처.
 *
 * - 짧게 누르기: 조각 선택(빈칸이면 선택 해제)
 * - 한 손가락으로 끌기: 화면 이동. 위아래는 [onPanY] 가 받는다
 * - 두 손가락: 확대/축소와 이동
 * - 길게 누른 뒤 끌기: 경계 근처면 그 조각 끝을 늘리거나 줄이고, 조각 안쪽이면 조각을 통째로 옮긴다.
 *   끄는 중 화면 가장자리에 닿으면 그쪽으로 화면이 밀린다([TimelineEdgeAutoScroller])
 * - 선택한 조각의 경계는 길게 누르지 않고 바로 끈다. 손잡이가 밝게 보이는 곳이라 끌면 늘어날 것으로 읽힌다.
 *   [onPanY] 가 있으면 옆으로 움직일 때만 끈다. 위아래로 밀려던 것이 길이를 바꾸면 안 된다
 *
 * 탭·이동·길게 누르기는 서로 배타적이다. 터치 슬롭을 넘으면 이동, 넘기 전에 떼면 탭,
 * 움직이지 않고 길게 누르고 있으면 길게 누르기로 갈린다.
 */
internal suspend fun PointerInputScope.timelineWaveformGestures(
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    timeline: () -> AudioEditTimeline,
    selectedClipIndex: () -> Int?,
    onTap: (ms: Long) -> Unit,
    onGrabStarted: (TimelineGrab) -> Unit,
    onGrabEnded: () -> Unit,
    onEdgeDragged: (index: Int, edge: AudioEditTimeline.Edge, ms: Long) -> Unit,
    onClipMoved: (index: Int, positionMs: Long) -> Unit,
    onPanY: ((Float) -> Unit)? = null,
) {
    awaitEachGesture {
        val down = awaitFirstDown()

        val selectedEdge = selectedClipIndex()?.let { selectedIndex ->
            val currentTimeline = timeline()
            findGrabbedEdge(
                viewport = viewport,
                timeline = currentTimeline,
                touchX = down.position.x,
                radiusPx = EDGE_TOUCH_RADIUS.toPx(),
            )?.takeIf { (index, _) -> index in currentTimeline.groupRangeOf(selectedIndex) }
        }
        suspend fun AwaitPointerEventScope.dragSelectedEdge(index: Int, edge: AudioEditTimeline.Edge) {
            onGrabStarted(TimelineGrab(clipIndex = index, edge = edge))
            trackTimelineGrab(
                down = down,
                viewport = viewport,
                autoScroller = autoScroller,
                onDrag = { ms -> onEdgeDragged(index, edge, ms) },
                onGrabEnded = onGrabEnded,
            )
        }
        if (selectedEdge != null && onPanY == null) {
            dragSelectedEdge(selectedEdge.first, selectedEdge.second)
            return@awaitEachGesture
        }

        val gesture = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            var decided: WaveformGesture? = null
            while (decided == null) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                decided = when {
                    event.changes.count { it.pressed } >= 2 || change?.isConsumed == true ->
                        WaveformGesture.Move(isSideways = false)

                    change == null || !change.pressed -> WaveformGesture.Tap
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop ->
                        (change.position - down.position).let { WaveformGesture.Move(isSideways = abs(it.x) > abs(it.y)) }

                    else -> null
                }
            }
            decided
        } ?: WaveformGesture.LongPress

        when (gesture) {
            WaveformGesture.Tap -> onTap(viewport.msAt(down.position.x))

            is WaveformGesture.Move ->
                if (gesture.isSideways && selectedEdge != null) {
                    dragSelectedEdge(selectedEdge.first, selectedEdge.second)
                } else {
                    panAndZoom(viewport, onPanY ?: {})
                }

            WaveformGesture.LongPress -> {
                val currentTimeline = timeline()
                val grabbedEdge = findGrabbedEdge(
                    viewport = viewport,
                    timeline = currentTimeline,
                    touchX = down.position.x,
                    radiusPx = EDGE_TOUCH_RADIUS.toPx(),
                )
                val downMs = viewport.msAt(down.position.x)
                val grabbedClipIndex = currentTimeline.clipIndexAt(downMs)

                // 경계를 먼저 본다. 경계도 조각도 아닌 빈칸이면 할 일이 없다.
                val grab = when {
                    grabbedEdge != null -> TimelineGrab(clipIndex = grabbedEdge.first, edge = grabbedEdge.second)
                    grabbedClipIndex != null -> TimelineGrab(clipIndex = grabbedClipIndex, edge = null)
                    else -> null
                }
                val onDrag: (Long) -> Unit = when {
                    grabbedEdge != null -> fun(ms: Long) {
                        onEdgeDragged(grabbedEdge.first, grabbedEdge.second, ms)
                    }

                    grabbedClipIndex != null -> {
                        // 누른 지점과 조각 시작 사이 거리를 유지해야 조각이 손가락 밑에서 튀지 않는다
                        val grabOffsetMs = downMs - currentTimeline.clips[grabbedClipIndex].positionMs
                        fun(ms: Long) { onClipMoved(grabbedClipIndex, ms - grabOffsetMs) }
                    }

                    else -> return@awaitEachGesture
                }
                onGrabStarted(grab ?: return@awaitEachGesture)
                trackTimelineGrab(
                    down = down,
                    viewport = viewport,
                    autoScroller = autoScroller,
                    onDrag = onDrag,
                    onGrabEnded = onGrabEnded,
                )
            }
        }
    }
}

/**
 * 누른 위치에서 가장 가까운 조각 경계. 반경 안에 없으면 null.
 *
 * 두 조각이 맞닿은 경계는 거리가 같으므로, 손가락이 그 조각 안쪽에 있는 경계를 고른다.
 * 왼쪽 조각 위를 눌렀으면 왼쪽 조각의 끝, 오른쪽 조각 위면 오른쪽 조각의 시작이다.
 */
private fun findGrabbedEdge(
    viewport: TimelineViewportState,
    timeline: AudioEditTimeline,
    touchX: Float,
    radiusPx: Float,
): Pair<Int, AudioEditTimeline.Edge>? {
    data class Candidate(
        val index: Int,
        val edge: AudioEditTimeline.Edge,
        val distance: Float,
        val isInside: Boolean,
        val radiusPx: Float,
    )

    // 병합한 묶음은 한 덩이라 양 끝 경계만 잡힌다
    return timeline.groupRanges
        .flatMap { group ->
            val startX = viewport.xOf(timeline.clips[group.first].positionMs)
            val endX = viewport.xOf(timeline.clips[group.last].positionEndMs)
            val clipRadiusPx = edgeTouchRadiusPx(clipWidthPx = endX - startX, maxRadiusPx = radiusPx)
            listOf(
                Candidate(group.first, AudioEditTimeline.Edge.Start, abs(touchX - startX), touchX >= startX, clipRadiusPx),
                Candidate(group.last, AudioEditTimeline.Edge.End, abs(touchX - endX), touchX <= endX, clipRadiusPx),
            )
        }
        .filter { it.distance <= it.radiusPx }
        .minWithOrNull(compareBy<Candidate> { it.distance }.thenBy { !it.isInside })
        ?.let { it.index to it.edge }
}
