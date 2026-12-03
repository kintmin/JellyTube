package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument

/**
 * 되돌릴 자리.
 *
 * 문서가 불변이라 **이전 것을 그대로 쌓아 두면 된다** — 바뀌지 않은 획과 레이어는 두 문서가 같은
 * 객체를 가리키므로, 쌓이는 것은 이번에 더해진 것뿐이다. 큰 비트맵을 체크포인트로 들고 있을
 * 이유가 없다.
 */
class ThumbnailEditHistory(
    private val maxSize: Int = MAX_SIZE,
) {

    private val undoStack = ArrayDeque<ThumbnailEditDocument>()
    private val redoStack = ArrayDeque<ThumbnailEditDocument>()

    private var isGestureOpen = false

    val canUndo: Boolean get() = undoStack.isNotEmpty()

    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** 새 변경을 기록한다. 되돌렸다가 다른 길로 가면 앞의 것은 버린다. */
    fun record(previous: ThumbnailEditDocument) {
        undoStack.addLast(previous)
        if (undoStack.size > maxSize) undoStack.removeFirst()
        redoStack.clear()
        isGestureOpen = false
    }

    /** 끌기 하나를 한 단계로 묶는다. 첫 변경에서 남겨 값이 안 바뀐 끌기는 빈 단계를 만들지 않는다. */
    fun recordOnce(previous: ThumbnailEditDocument) {
        if (isGestureOpen) return
        record(previous)
        isGestureOpen = true
    }

    fun endGesture() {
        isGestureOpen = false
    }

    fun undo(current: ThumbnailEditDocument): ThumbnailEditDocument? {
        val previous = undoStack.removeLastOrNull() ?: return null
        isGestureOpen = false
        redoStack.addLast(current)
        return previous
    }

    fun redo(current: ThumbnailEditDocument): ThumbnailEditDocument? {
        val next = redoStack.removeLastOrNull() ?: return null
        isGestureOpen = false
        undoStack.addLast(current)
        return next
    }

    companion object {

        /** 구조를 공유해 메모리는 싸지만 무한히 쌓을 이유는 없다. */
        const val MAX_SIZE = 50
    }
}
