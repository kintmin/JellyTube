package com.kintmin.presentation.ui.karaoke_pitch_edit.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.unit.dp
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet
import com.kintmin.presentation.ui.custom_ui.timeline.EDGE_TOUCH_RADIUS
import com.kintmin.presentation.ui.custom_ui.timeline.TimelineEdgeAutoScroller
import com.kintmin.presentation.ui.custom_ui.timeline.TimelineViewportState
import com.kintmin.presentation.ui.custom_ui.timeline.edgeTouchRadiusPx
import com.kintmin.presentation.ui.custom_ui.timeline.panAndZoom
import com.kintmin.presentation.ui.custom_ui.timeline.trackTimelineGrab
import com.kintmin.presentation.ui.karaoke_pitch.view.PitchRollAxis
import kotlin.math.abs

/** 행이 얇아도 위아래로 이만큼은 음표를 누른 것으로 본다. 48dp 터치 영역의 절반이다. */
private val NOTE_TOUCH_HALF_HEIGHT = 24.dp

/** 짧은 음표도 누를 수 있게 좌우로 넓혀 보는 거리. */
private val NOTE_TOUCH_SLOP_X = 8.dp

private enum class RollGesture { Tap, Move, LongPress }

/**
 * 음표 편집 롤의 제스처.
 *
 * - 짧게 누르기: 음표면 고르고, 빈칸이면 그 시각으로 옮긴다
 * - 한 손가락 끌기: 화면 이동. 두 손가락: 확대/축소
 * - 고른 음표의 양 끝: 바로 끌어 길이를 바꾼다(audio-edit 과 같은 손맛)
 * - 고른 음표의 몸통을 위아래로 끌기: 음높이를 바꾼다. 옆으로 끌면 화면 이동이다
 * - 빈칸 길게 누르기: 그 시각과 높이에 음표를 넣는다
 */
internal suspend fun PointerInputScope.karaokePitchEditRollGestures(
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    axis: () -> PitchRollAxis,
    notes: () -> List<PitchNote>,
    selectedIndex: () -> Int?,
    onTapNote: (index: Int) -> Unit,
    onTapEmpty: (ms: Long) -> Unit,
    onLongPressEmpty: (ms: Long, midi: Int) -> Unit,
    onGrabStarted: (edge: PitchNoteSheet.Edge?) -> Unit,
    onDragEdge: (index: Int, edge: PitchNoteSheet.Edge, ms: Long) -> Unit,
    onDragPitch: (index: Int, midi: Int) -> Unit,
    onGrabEnded: () -> Unit,
) {
    fun noteAt(position: Offset): Int? {
        val rollAxis = axis()
        val slopX = NOTE_TOUCH_SLOP_X.toPx()
        val halfHeight = maxOf(rollAxis.rowHeight / 2, NOTE_TOUCH_HALF_HEIGHT.toPx())
        return notes().withIndex()
            .filter { (_, note) ->
                position.x >= viewport.xOf(note.startMs) - slopX && position.x <= viewport.xOf(note.endMs) + slopX &&
                    abs(position.y - (rollAxis.yOf(note.midi) + rollAxis.rowHeight / 2)) <= halfHeight
            }
            // 좌우로 넓혀 본 탓에 이웃 둘이 걸리면 손가락 시각을 덮는 쪽을 고른다
            .minByOrNull { (_, note) ->
                val ms = viewport.msAt(position.x)
                if (ms in note.startMs until note.endMs) 0L else minOf(abs(ms - note.startMs), abs(ms - note.endMs))
            }
            ?.index
    }

    fun selectedEdgeAt(index: Int, position: Offset): PitchNoteSheet.Edge? {
        val note = notes().getOrNull(index) ?: return null
        val rollAxis = axis()
        val halfHeight = maxOf(rollAxis.rowHeight / 2, NOTE_TOUCH_HALF_HEIGHT.toPx())
        if (abs(position.y - (rollAxis.yOf(note.midi) + rollAxis.rowHeight / 2)) > halfHeight) return null
        val startX = viewport.xOf(note.startMs)
        val endX = viewport.xOf(note.endMs)
        val radius = edgeTouchRadiusPx(clipWidthPx = endX - startX, maxRadiusPx = EDGE_TOUCH_RADIUS.toPx())
        val toStart = abs(position.x - startX)
        val toEnd = abs(position.x - endX)
        return when {
            toStart > radius && toEnd > radius -> null
            toStart <= toEnd -> PitchNoteSheet.Edge.Start
            else -> PitchNoteSheet.Edge.End
        }
    }

    awaitEachGesture {
        val down = awaitFirstDown()
        val selected = selectedIndex()?.takeIf { it in notes().indices }

        val edge = selected?.let { selectedEdgeAt(it, down.position) }
        if (selected != null && edge != null) {
            onGrabStarted(edge)
            trackTimelineGrab(
                down = down,
                viewport = viewport,
                autoScroller = autoScroller,
                onDrag = { ms -> onDragEdge(selected, edge, ms) },
                onGrabEnded = onGrabEnded,
            )
            return@awaitEachGesture
        }

        var moved = Offset.Zero
        val gesture = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            var decided: RollGesture? = null
            while (decided == null) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                decided = when {
                    event.changes.count { it.pressed } >= 2 -> RollGesture.Move
                    change == null || !change.pressed -> RollGesture.Tap
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop -> {
                        moved = change.position - down.position
                        RollGesture.Move
                    }

                    else -> null
                }
            }
            decided
        } ?: RollGesture.LongPress

        when (gesture) {
            RollGesture.Tap -> noteAt(down.position)?.let(onTapNote) ?: onTapEmpty(viewport.msAt(down.position.x))

            RollGesture.Move -> {
                val isPitchDrag = selected != null && abs(moved.y) > abs(moved.x) && noteAt(down.position) == selected
                if (selected != null && isPitchDrag) {
                    onGrabStarted(null)
                    // 제스처가 취소돼도 잡힘 표시와 고정한 세로 범위가 남지 않게 한다
                    try {
                        trackPitch(down, axis) { midi -> onDragPitch(selected, midi) }
                    } finally {
                        onGrabEnded()
                    }
                } else {
                    panAndZoom(viewport)
                }
            }

            RollGesture.LongPress -> {
                val noteIndex = noteAt(down.position)
                if (noteIndex != null) {
                    onTapNote(noteIndex)
                } else {
                    onLongPressEmpty(viewport.msAt(down.position.x), axis().midiAt(down.position.y))
                }
            }
        }
    }
}

/** 손가락을 뗄 때까지 손가락 높이의 음을 알린다. 세로 범위는 끄는 동안 고정되므로 보이는 행 안으로 묶는다. */
private suspend fun AwaitPointerEventScope.trackPitch(
    down: PointerInputChange,
    axis: () -> PitchRollAxis,
    onPitch: (Int) -> Unit,
) {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
        if (!change.pressed) break
        val rollAxis = axis()
        onPitch(rollAxis.midiAt(change.position.y).coerceIn(rollAxis.visibleMidiRange))
        change.consume()
    }
}
