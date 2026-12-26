package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import com.kintmin.presentation.gesture.timeline.panAndZoom
import com.kintmin.presentation.ui.melody_edit.MelodySelectionBox
import kotlin.math.abs

/** 간격보다 짧은 음표도 누를 수 있게 좌우로 넓혀 보는 거리. */
private val NOTE_TOUCH_SLOP_X = 8.dp

/** 누르면 [onTap], 한 손가락으로 끌면 화면 이동, 두 손가락이면 확대/축소. 위아래 이동은 [onPanY] 가 받는다. */
internal suspend fun PointerInputScope.tapOrPan(
    viewport: TimelineViewportState,
    onPanY: (Float) -> Unit,
    onTap: (Offset) -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    if (awaitPress(down) == Press.Tap) onTap(down.position) else panAndZoom(viewport, onPanY)
}

/**
 * 음표를 찍는 화면의 제스처.
 *
 * - 음표에 닿으면 바로 [onPressNote], 떼거나 두 손가락이 되면 [onReleaseNote]
 * - 짧게 누르기: 음표면 [onTapNote], 빈칸이면 [onTapEmpty]
 * - 음표를 끌면 자리와 음높이가, 고른 음표의 뒤 끝을 끌면 길이가 바뀐다
 * - 빈칸을 길게 누른 채 끌면 사각형에 걸린 음표들을 고른다
 * - 그 밖의 끌기는 화면 이동과 확대/축소다
 */
internal suspend fun PointerInputScope.melodyRollGestures(
    viewport: TimelineViewportState,
    rowsState: MelodyRollRowsState,
    autoScroller: TimelineEdgeAutoScroller,
    score: () -> MelodyScore,
    notes: () -> List<MelodyNote>,
    gridTick: () -> Int,
    selectedIndices: () -> Set<Int>,
    resizableIndex: () -> Int?,
    onPressNote: (index: Int) -> Unit,
    onReleaseNote: () -> Unit,
    onTapNote: (index: Int) -> Unit,
    onTapEmpty: (tick: Int, midi: Int) -> Unit,
    onDragNote: (index: Int, deltaTick: Int, deltaRow: Int) -> Unit,
    onDragNoteEnd: (index: Int, deltaTick: Int) -> Unit,
    onGrabEnded: () -> Unit,
    onSelectionBoxStarted: () -> Unit,
    onDragSelectionBox: (MelodySelectionBox) -> Unit,
    onSelectionBoxEnded: () -> Unit,
) {
    fun tickAt(x: Float): Int = score().tickAt(viewport.msAt(x))
    fun startX(note: MelodyNote): Float = viewport.xOf(score().msOf(note.startTick))
    fun endX(note: MelodyNote): Float = viewport.xOf(score().msOf(note.endTick))

    fun noteAt(position: Offset): Int? = notes().indexTouchedAt(
        tick = tickAt(position.x),
        isInRow = { rowsState.isOn(it, position.y) },
        score = score(),
        gridTick = gridTick(),
        slopTick = score().tickAt((NOTE_TOUCH_SLOP_X.toPx() * viewport.msPerPx).toLong()),
    )

    var isNotePressed = false
    fun pressNote(index: Int) {
        if (isNotePressed) return
        isNotePressed = true
        onPressNote(index)
    }

    fun releaseNote() {
        if (!isNotePressed) return
        isNotePressed = false
        onReleaseNote()
    }

    fun endGrab() {
        releaseNote()
        onGrabEnded()
    }

    suspend fun AwaitPointerEventScope.trackSelectionBox(down: PointerInputChange) {
        val fromTick = tickAt(down.position.x)
        val fromRow = rowsState.rowAt(down.position.y)
        fun report(position: Offset) =
            onDragSelectionBox(MelodySelectionBox(fromTick, tickAt(position.x), fromRow, rowsState.visibleRowAt(position.y)))
        onSelectionBoxStarted()
        report(down.position)
        trackGrab(down, viewport, autoScroller, rowsState::pan, onSelectionBoxEnded, ::report)
    }

    suspend fun AwaitPointerEventScope.trackGesture(down: PointerInputChange) {
        val downTick = tickAt(down.position.x)
        val downRow = rowsState.rowAt(down.position.y)
        val resizable = resizableIndex()
        val note = resizable?.let(notes()::getOrNull)

        if (resizable != null && note != null && rowsState.midiAt(down.position.y) == note.midi) {
            val outer = EDGE_TOUCH_RADIUS.toPx()
            val inner = edgeTouchRadiusPx(clipWidthPx = endX(note) - startX(note), maxRadiusPx = outer)
            val x = down.position.x
            // 바로 뒤에 붙은 음표를 누른 것은 끝을 잡은 것이 아니다
            val isOnOtherNote = noteAt(down.position).let { it != null && it != resizable }
            if (!isOnOtherNote && x in endX(note) - inner..endX(note) + outer) {
                val isOutside = x > endX(note)
                // 바깥쪽은 빈칸을 누른 것일 수 있어 끌기 시작해야 음표를 잡은 것이 된다
                if (!isOutside) pressNote(resizable)
                // 손잡이를 잡고 머문 것이 고르기가 되지 않게, 손잡이에서 떨어진 쪽만 길게 누르기로 본다
                when (awaitPress(down, isLongPressable = x > endX(note) + outer / 2)) {
                    Press.Tap -> if (isOutside) onTapEmpty(downTick, note.midi) else onTapNote(resizable)
                    Press.Drag -> {
                        pressNote(resizable)
                        trackGrab(down, viewport, autoScroller, rowsState::pan, ::endGrab) {
                            onDragNoteEnd(resizable, tickAt(it.x) - downTick)
                        }
                    }

                    Press.Long -> trackSelectionBox(down)
                    Press.Other -> {
                        releaseNote()
                        panAndZoom(viewport, rowsState::pan)
                    }
                }
                return
            }
        }

        // 겹친 음표를 다시 끌 때 밑에 있는 것이 딸려 오지 않게, 고른 음표를 먼저 본다
        val index = selectedIndices().firstOrNull {
            val selected = notes().getOrNull(it)
            selected != null && selected.midi == rowsState.midiAt(down.position.y) &&
                downTick in selected.startTick until selected.endTick
        } ?: noteAt(down.position)
        if (index != null) pressNote(index)
        // 음표 위에서는 잠깐 머문 뒤에 끌어도 그 음표를 옮긴다
        val press = awaitPress(down, isLongPressable = index == null)
        when {
            press == Press.Long -> trackSelectionBox(down)
            press == Press.Tap && index != null -> onTapNote(index)
            press == Press.Tap -> onTapEmpty(downTick, rowsState.midiAt(down.position.y))
            press == Press.Drag && index != null -> trackGrab(down, viewport, autoScroller, rowsState::pan, ::endGrab) {
                onDragNote(index, tickAt(it.x) - downTick, rowsState.visibleRowAt(it.y) - downRow)
            }

            else -> {
                releaseNote()
                panAndZoom(viewport, rowsState::pan)
            }
        }
    }

    awaitEachGesture {
        val down = awaitFirstDown()
        viewport.isTouched = true
        try {
            trackGesture(down)
        } finally {
            releaseNote()
            viewport.isTouched = false
        }
    }
}

/**
 * 누른 자리의 음표. 넓혀 보는 [slopTick] 은 음표가 걸친 칸을 넘지 않는다. 넘으면 옆의 빈칸을 눌러도 찍히지 않고,
 * 누르면 지우는 드럼은 이웃이 지워진다. 축소해서 칸이 [slopTick] 보다 좁으면 칸을 가려 누를 수 없으므로 음표를 먼저 본다.
 */
internal fun List<MelodyNote>.indexTouchedAt(
    tick: Int,
    isInRow: (MelodyNote) -> Boolean,
    score: MelodyScore,
    gridTick: Int,
    slopTick: Int,
): Int? {
    val isCellPressable = gridTick >= slopTick
    return withIndex()
        .filter { (_, note) ->
            val cellStart = if (isCellPressable) score.gridCellAt(note.startTick, gridTick).first else 0
            val cellEnd = if (isCellPressable) score.gridCellAt(note.endTick - 1, gridTick).last + 1 else Int.MAX_VALUE
            isInRow(note) &&
                tick >= maxOf(note.startTick - slopTick, cellStart) &&
                tick < minOf(note.endTick + slopTick, cellEnd)
        }
        // 넓혀 본 탓에 이웃 둘이 걸리면 손가락 자리를 덮는 쪽을 고른다
        .minByOrNull { (_, note) ->
            if (tick in note.startTick until note.endTick) 0 else minOf(abs(tick - note.startTick), abs(tick - note.endTick))
        }
        ?.index
}

private enum class Press { Tap, Drag, Long, Other }

/**
 * 움직이지 않고 떼면 [Press.Tap], 한 손가락으로 움직이면 그 자리에서 [Press.Drag] 다. 손가락이 더 닿으면 [Press.Other] 다.
 * [isLongPressable] 이면 움직이지 않고 오래 누르고 있을 때 [Press.Long] 이다.
 */
private suspend fun AwaitPointerEventScope.awaitPress(down: PointerInputChange, isLongPressable: Boolean = false): Press {
    if (!isLongPressable) return awaitRelease(down)
    return withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitRelease(down) } ?: Press.Long
}

private suspend fun AwaitPointerEventScope.awaitRelease(down: PointerInputChange): Press {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id } ?: return Press.Other
        if (event.changes.count { it.pressed } >= 2 || change.isConsumed) return Press.Other
        if (!change.pressed) return Press.Tap
        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) return Press.Drag
    }
}

/**
 * 손가락을 뗄 때까지 [onDrag] 로 자리를 알린다. 좌우 가장자리에 닿으면 화면이 밀리고 그때도 알린다.
 * 손가락이 더 닿으면 확대하려던 것이므로 처음 자리로 되돌리고 확대/축소로 넘긴다.
 */
private suspend fun AwaitPointerEventScope.trackGrab(
    down: PointerInputChange,
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    onPanY: (Float) -> Unit,
    onGrabEnded: () -> Unit,
    onDrag: (Offset) -> Unit,
) {
    var y = down.position.y
    val downMs = viewport.msAt(down.position.x)
    var isPinched = false
    autoScroller.start(pointerX = down.position.x, onScrolled = { x -> onDrag(Offset(x, y)) })
    // 제스처가 취소돼도 되돌리기 묶음이 열린 채 남지 않게 한다
    try {
        while (true) {
            val event = awaitPointerEvent()
            isPinched = event.changes.count { it.pressed } >= 2
            if (isPinched) {
                onDrag(Offset(viewport.xOf(downMs), down.position.y))
                break
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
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
    if (isPinched) panAndZoom(viewport, onPanY)
}
