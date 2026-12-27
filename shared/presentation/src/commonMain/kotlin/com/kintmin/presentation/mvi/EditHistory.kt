package com.kintmin.presentation.mvi

/** 되돌릴 자리. [T] 가 불변이라 이전 것을 그대로 쌓는다. */
class EditHistory<T : Any>(
    private val maxSize: Int = MAX_SIZE,
) {

    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()

    private var isGestureOpen = false

    val canUndo: Boolean get() = undoStack.isNotEmpty()

    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** 새 변경을 기록한다. 되돌렸다가 다른 길로 가면 앞의 것은 버린다. */
    fun record(previous: T) {
        undoStack.addLast(previous)
        if (undoStack.size > maxSize) undoStack.removeFirst()
        redoStack.clear()
        isGestureOpen = false
    }

    /** 끌기 하나, 잇달아 누른 밀기를 한 단계로 묶는다. 값이 안 바뀐 끌기는 빈 단계를 만들지 않는다. */
    fun recordOnce(previous: T) {
        if (isGestureOpen) return
        record(previous)
        isGestureOpen = true
    }

    fun endGesture() {
        isGestureOpen = false
    }

    fun undo(current: T): T? {
        val previous = undoStack.removeLastOrNull() ?: return null
        isGestureOpen = false
        redoStack.addLast(current)
        return previous
    }

    fun redo(current: T): T? {
        val next = redoStack.removeLastOrNull() ?: return null
        isGestureOpen = false
        undoStack.addLast(current)
        return next
    }

    companion object {
        const val MAX_SIZE = 50
    }
}
