package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.unit.dp
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.gesture.timeline.EDGE_TOUCH_RADIUS
import com.kintmin.presentation.gesture.timeline.TimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.edgeTouchRadiusPx
import kotlin.math.abs

/** 짧은 음표도 누를 수 있게 좌우로 넓혀 보는 거리. */
private val NOTE_TOUCH_SLOP_X = 8.dp

/** 누르면 [onTap], 한 손가락으로 끌면 화면 이동, 두 손가락이면 확대/축소. 위아래 이동은 [onPanY] 가 받는다. */
internal suspend fun PointerInputScope.tapOrPan(
    viewport: TimelineViewportState,
    onPanY: (Float) -> Unit,
    onTap: (Offset) -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    if (awaitTap(down)) onTap(down.position) else panAndZoom(viewport, onPanY)
}

/**
 * 음표를 찍는 화면의 제스처.
 *
 * - 짧게 누르기: 음표면 [onTapNote], 빈칸이면 [onTapEmpty]
 * - 고른 음표의 뒤 끝을 끌면 길이가, 몸통을 끌면 자리와 음높이가 바뀐다
 * - 그 밖의 끌기는 화면 이동과 확대/축소다
 */
internal suspend fun PointerInputScope.melodyRollGestures(
    viewport: TimelineViewportState,
    rowsState: MelodyRollRowsState,
    autoScroller: TimelineEdgeAutoScroller,
    score: () -> MelodyScore,
    notes: () -> List<MelodyNote>,
    selectedIndex: () -> Int?,
    onTapNote: (index: Int) -> Unit,
    onTapEmpty: (tick: Int, midi: Int) -> Unit,
    onDragNote: (index: Int, startTick: Int, midi: Int) -> Unit,
    onDragNoteEnd: (index: Int, endTick: Int) -> Unit,
    onGrabEnded: () -> Unit,
) {
    fun tickAt(x: Float): Int = score().tickAt(viewport.msAt(x))
    fun startX(note: MelodyNote): Float = viewport.xOf(score().msOf(note.startTick))
    fun endX(note: MelodyNote): Float = viewport.xOf(score().msOf(note.endTick))

    fun noteAt(position: Offset): Int? {
        val midi = rowsState.midiAt(position.y)
        val slop = NOTE_TOUCH_SLOP_X.toPx()
        return notes().withIndex()
            .filter { (_, note) -> note.midi == midi && position.x in startX(note) - slop..endX(note) + slop }
            // 넓혀 본 탓에 이웃 둘이 걸리면 손가락 자리를 덮는 쪽을 고른다
            .minByOrNull { (_, note) ->
                if (position.x in startX(note)..endX(note)) 0f
                else minOf(abs(position.x - startX(note)), abs(position.x - endX(note)))
            }
            ?.index
    }

    awaitEachGesture {
        val down = awaitFirstDown()
        val selected = selectedIndex()?.takeIf { it in notes().indices }
        val note = selected?.let { notes()[it] }

        if (selected != null && note != null && rowsState.midiAt(down.position.y) == note.midi) {
            val outer = EDGE_TOUCH_RADIUS.toPx()
            val inner = edgeTouchRadiusPx(clipWidthPx = endX(note) - startX(note), maxRadiusPx = outer)
            val x = down.position.x
            // 바로 뒤에 붙은 음표를 누른 것은 끝을 잡은 것이 아니다
            val isOnOtherNote = noteAt(down.position).let { it != null && it != selected }
            if (!isOnOtherNote && x in endX(note) - inner..endX(note) + outer) {
                if (awaitTap(down)) {
                    if (x > endX(note)) onTapEmpty(tickAt(x), note.midi) else onTapNote(selected)
                } else {
                    trackGrab(down, autoScroller, onGrabEnded) { onDragNoteEnd(selected, tickAt(it.x)) }
                }
                return@awaitEachGesture
            }
            if (x in startX(note)..endX(note)) {
                if (awaitTap(down)) {
                    onTapNote(selected)
                } else {
                    val grabbedTick = tickAt(x) - note.startTick
                    trackGrab(down, autoScroller, onGrabEnded) {
                        onDragNote(selected, tickAt(it.x) - grabbedTick, rowsState.visibleMidiAt(it.y))
                    }
                }
                return@awaitEachGesture
            }
        }

        if (awaitTap(down)) {
            val index = noteAt(down.position)
            if (index != null) onTapNote(index) else onTapEmpty(tickAt(down.position.x), rowsState.midiAt(down.position.y))
        } else {
            panAndZoom(viewport, rowsState::pan)
        }
    }
}

/** 움직이지 않고 떼면 true. 움직이거나 손가락이 더 닿으면 그 자리에서 false 다. */
private suspend fun AwaitPointerEventScope.awaitTap(down: PointerInputChange): Boolean {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id } ?: return false
        if (event.changes.count { it.pressed } >= 2 || change.isConsumed) return false
        if (!change.pressed) return true
        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) return false
    }
}

private suspend fun AwaitPointerEventScope.panAndZoom(viewport: TimelineViewportState, onPanY: (Float) -> Unit) {
    while (true) {
        val event = awaitPointerEvent()
        val pressedCount = event.changes.count { it.pressed }
        if (pressedCount == 0) break
        if (pressedCount >= 2) viewport.zoom(zoom = event.calculateZoom(), focusX = event.calculateCentroid().x)
        val pan = event.calculatePan()
        viewport.pan(pan.x)
        onPanY(pan.y)
        event.changes.forEach(PointerInputChange::consume)
    }
}

/** 손가락을 뗄 때까지 [onDrag] 로 자리를 알린다. 좌우 가장자리에 닿으면 화면이 밀리고 그때도 알린다. */
private suspend fun AwaitPointerEventScope.trackGrab(
    down: PointerInputChange,
    autoScroller: TimelineEdgeAutoScroller,
    onGrabEnded: () -> Unit,
    onDrag: (Offset) -> Unit,
) {
    var y = down.position.y
    autoScroller.start(pointerX = down.position.x, onScrolled = { x -> onDrag(Offset(x, y)) })
    // 제스처가 취소돼도 되돌리기 묶음이 열린 채 남지 않게 한다
    try {
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            y = change.position.y
            onDrag(change.position)
            autoScroller.update(change.position.x)
            change.consume()
        }
    } finally {
        autoScroller.stop()
        onGrabEnded()
    }
}
