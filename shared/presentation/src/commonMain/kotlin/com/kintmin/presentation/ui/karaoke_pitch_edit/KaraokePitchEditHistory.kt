package com.kintmin.presentation.ui.karaoke_pitch_edit

import com.kintmin.domain.karaoke_pitch.model.PitchNote

/** 되돌릴 자리. 목록이 불변이라 이전 것을 그대로 쌓는다. */
class KaraokePitchEditHistory(
    private val maxSize: Int = MAX_SIZE,
) {

    /** [shiftedMs] 도 함께 되돌려야 화면의 밀린 값이 음표와 맞는다. */
    data class Step(val notes: List<PitchNote>, val shiftedMs: Long)

    private val undoStack = ArrayDeque<Step>()
    private val redoStack = ArrayDeque<Step>()

    private var isGestureOpen = false

    val canUndo: Boolean get() = undoStack.isNotEmpty()

    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** 새 변경을 기록한다. 되돌렸다가 다른 길로 가면 앞의 것은 버린다. */
    fun record(previous: Step) {
        undoStack.addLast(previous)
        if (undoStack.size > maxSize) undoStack.removeFirst()
        redoStack.clear()
        isGestureOpen = false
    }

    /** 끌기 하나, 잇달아 누른 밀기를 한 단계로 묶는다. 값이 안 바뀐 끌기는 빈 단계를 만들지 않는다. */
    fun recordOnce(previous: Step) {
        if (isGestureOpen) return
        record(previous)
        isGestureOpen = true
    }

    fun endGesture() {
        isGestureOpen = false
    }

    fun undo(current: Step): Step? {
        val previous = undoStack.removeLastOrNull() ?: return null
        isGestureOpen = false
        redoStack.addLast(current)
        return previous
    }

    fun redo(current: Step): Step? {
        val next = redoStack.removeLastOrNull() ?: return null
        isGestureOpen = false
        undoStack.addLast(current)
        return next
    }

    companion object {
        const val MAX_SIZE = 50
    }
}
