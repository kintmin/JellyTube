package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailEditHistoryTest {

    private val history = ThumbnailEditHistory()

    private fun document(strokeCount: Int): ThumbnailEditDocument {
        var document = ThumbnailEditDocument.empty()
        repeat(strokeCount) { index ->
            document = document.addPenStroke(
                ThumbnailStroke.Pen(
                    points = listOf(ThumbnailPoint(x = index, y = index)),
                    widthPx = 4f,
                    colorArgb = 0,
                    opacity = 1f,
                )
            )
        }
        return document
    }

    @Test
    fun `아무것도 하지 않았으면 되돌릴 것이 없다`() {
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
        assertNull(history.undo(document(0)))
        assertNull(history.redo(document(0)))
    }

    @Test
    fun `되돌리면 이전 문서가 나오고 다시하기가 열린다`() {
        val before = document(0)
        val after = document(1)
        history.record(before)

        assertEquals(before, history.undo(after))
        assertFalse(history.canUndo)
        assertTrue(history.canRedo)
    }

    @Test
    fun `다시하면 되돌리기 전으로 간다`() {
        val before = document(0)
        val after = document(1)
        history.record(before)
        history.undo(after)

        assertEquals(after, history.redo(before))
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
    }

    @Test
    fun `되돌린 뒤 다른 길로 가면 앞의 것은 버린다`() {
        val first = document(0)
        val second = document(1)
        history.record(first)
        history.undo(second)
        assertTrue(history.canRedo)

        history.record(first)

        assertFalse(history.canRedo)
    }

    @Test
    fun `상한을 넘으면 가장 오래된 것부터 버린다`() {
        val small = ThumbnailEditHistory(maxSize = 2)
        val documents = List(4) { document(it) }

        documents.forEach { small.record(it) }

        // 가장 최근 둘만 남는다
        assertEquals(documents[3], small.undo(document(9)))
        assertEquals(documents[2], small.undo(documents[3]))
        assertFalse(small.canUndo)
    }

    @Test
    fun `끌기 한 번은 되돌릴 자리를 한 번만 남긴다`() {
        val start = document(0)
        history.recordOnce(start)
        history.recordOnce(document(1))
        history.recordOnce(document(2))

        assertEquals(start, history.undo(document(3)))
        assertFalse(history.canUndo)
    }

    @Test
    fun `끌기를 닫으면 다음 끌기가 새 단계를 남긴다`() {
        history.recordOnce(document(0))
        history.endGesture()
        history.recordOnce(document(1))

        assertEquals(document(1), history.undo(document(2)))
        assertEquals(document(0), history.undo(document(1)))
    }

    @Test
    fun `끌기 사이에 다른 편집이 끼면 그것도 한 단계다`() {
        history.recordOnce(document(0))
        history.record(document(1))
        history.recordOnce(document(2))

        assertEquals(document(2), history.undo(document(3)))
        assertEquals(document(1), history.undo(document(2)))
        assertEquals(document(0), history.undo(document(1)))
    }

    @Test
    fun `되돌린 뒤의 끌기는 새 단계를 남긴다`() {
        history.recordOnce(document(0))
        history.undo(document(1))
        history.recordOnce(document(2))

        assertTrue(history.canUndo)
        assertEquals(document(2), history.undo(document(3)))
    }
}
