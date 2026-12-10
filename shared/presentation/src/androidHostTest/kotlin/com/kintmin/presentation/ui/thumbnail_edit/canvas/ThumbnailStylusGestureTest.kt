package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.IntSize
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.coroutines.suspendCoroutine

class ThumbnailStylusGestureTest {

    @Test
    fun `손바닥을 먼저 얹고 펜을 대도 펜을 알아챈다`() {
        var stylusCount = 0
        val gesture = PointerScript()
            .down(PALM)
            .down(STYLUS)

        gesture.run { watchCanvasTouch(onTouched = {}, onStylus = { stylusCount++ }) }

        assertEquals(1, stylusCount)
    }

    @Test
    fun `펜 전용이면 손바닥을 얹은 채 두 번째 획도 긋는다`() {
        val strokes = mutableListOf<List<ThumbnailPoint>>()
        val gesture = PointerScript()
            .down(PALM)
            .down(STYLUS, at = Offset(10f, 10f)).move(STYLUS, to = Offset(20f, 10f)).up(STYLUS)
            .down(STYLUS, at = Offset(10f, 30f)).move(STYLUS, to = Offset(20f, 30f)).up(STYLUS)

        gesture.run { drawStrokes(isStylusOnly = true, onStrokeDrawn = { strokes += it }) }

        assertEquals(2, strokes.size)
    }

    @Test
    fun `펜 전용에서 손바닥을 얹은 채 펜을 띄워 대기만 해도 다음 획을 놓치지 않는다`() {
        val strokes = mutableListOf<List<ThumbnailPoint>>()
        val gesture = PointerScript()
            .down(PALM)
            .hover(STYLUS)
            .down(STYLUS, at = Offset(10f, 10f)).move(STYLUS, to = Offset(20f, 10f)).up(STYLUS)

        gesture.run { drawStrokes(isStylusOnly = true, onStrokeDrawn = { strokes += it }) }

        assertEquals(1, strokes.size)
    }

    @Test
    fun `첫 펜 획 도중 펜 전용이 켜져도 그 획은 남는다`() {
        var isStylusOnly = false
        val drawingState = ThumbnailDrawingState()
        val strokes = mutableListOf<List<ThumbnailPoint>>()
        val gesture = PointerScript()
            .down(STYLUS, at = Offset(10f, 10f))
            .onNext { isStylusOnly = true }
            .move(STYLUS, to = Offset(20f, 10f)).up(STYLUS)

        gesture.run {
            drawStrokes(drawingState = drawingState, isStylusOnly = { isStylusOnly }, onStrokeDrawn = { strokes += it })
        }

        assertEquals(1, strokes.size)
        assertFalse(drawingState.isDrawing)
    }

    @Test
    fun `펜 전용이 켜지기 전 손바닥을 먼저 얹고 펜을 대면 손바닥 획을 버리고 펜으로 긋는다`() {
        val strokes = mutableListOf<List<ThumbnailPoint>>()
        val gesture = PointerScript()
            .down(PALM, at = Offset(500f, 500f)).move(PALM, to = Offset(510f, 500f))
            .down(STYLUS, at = Offset(10f, 10f)).move(STYLUS, to = Offset(20f, 10f)).up(STYLUS)

        gesture.run { drawStrokes(isStylusOnly = false, onStrokeDrawn = { strokes += it }) }

        assertEquals(1, strokes.size)
        assertTrue(strokes.single().all { it.y == 10 })
    }

    @Test
    fun `펜으로 긋는 중에 손바닥이 닿아도 획이 끊기지 않는다`() {
        val strokes = mutableListOf<List<ThumbnailPoint>>()
        val gesture = PointerScript()
            .down(STYLUS, at = Offset(10f, 10f))
            .down(PALM, at = Offset(500f, 500f))
            .move(STYLUS, to = Offset(20f, 10f)).up(STYLUS)

        gesture.run { drawStrokes(isStylusOnly = false, onStrokeDrawn = { strokes += it }) }

        assertEquals(1, strokes.size)
    }

    @Test
    fun `펜 뒤쪽 지우개 끝으로 대면 지우는 획이다`() {
        val drawingState = ThumbnailDrawingState()
        val gesture = PointerScript()
            .down(ERASER, at = Offset(10f, 10f)).move(ERASER, to = Offset(20f, 10f)).up(ERASER)

        gesture.run { drawStrokes(drawingState = drawingState, isStylusOnly = false, onStrokeDrawn = {}) }

        assertTrue(drawingState.isErasing)
    }

    @Test
    fun `펜 전용이 아니면 두 번째 손가락이 긋던 획을 버린다`() {
        val drawingState = ThumbnailDrawingState()
        val strokes = mutableListOf<List<ThumbnailPoint>>()
        val gesture = PointerScript()
            .down(FINGER, at = Offset(10f, 10f))
            .down(PALM)

        gesture.run { drawStrokes(drawingState = drawingState, isStylusOnly = false, onStrokeDrawn = { strokes += it }) }

        assertTrue(strokes.isEmpty())
        assertFalse(drawingState.isDrawing)
    }

    @Test
    fun `펜을 뗀 뒤 남은 손바닥이 미끄러져도 캔버스는 움직이지 않는다`() {
        var transformCount = 0
        val gesture = PointerScript()
            .down(PALM)
            .down(STYLUS).up(STYLUS)
            .move(PALM, to = Offset(200f, 200f))

        gesture.run {
            transformCanvas(allowOneFinger = true, yieldsToStylus = true) { _, _, _ -> transformCount++ }
        }

        assertEquals(0, transformCount)
    }

    @Test
    fun `펜이 닿지 않은 제스처에서는 한 손가락으로 민다`() {
        var transformCount = 0
        val gesture = PointerScript()
            .down(FINGER)
            .move(FINGER, to = Offset(200f, 200f))

        gesture.run {
            transformCanvas(allowOneFinger = true, yieldsToStylus = true) { _, _, _ -> transformCount++ }
        }

        assertEquals(1, transformCount)
    }

    @Test
    fun `지우는 획은 넘긴 뒤에도 다음 획이 시작될 때까지 지우는 획이다`() {
        val drawingState = ThumbnailDrawingState()
        drawingState.start(Offset(10f, 10f), isErasing = true)
        drawingState.take()

        assertTrue(drawingState.isErasing)

        drawingState.start(Offset(10f, 10f))

        assertFalse(drawingState.isErasing)
    }

    private suspend fun AwaitPointerEventScope.drawStrokes(
        drawingState: ThumbnailDrawingState = ThumbnailDrawingState(),
        isStylusOnly: Boolean,
        onStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
    ) = drawStrokes(drawingState = drawingState, isStylusOnly = { isStylusOnly }, onStrokeDrawn = onStrokeDrawn)

    private suspend fun AwaitPointerEventScope.drawStrokes(
        drawingState: ThumbnailDrawingState,
        isStylusOnly: () -> Boolean,
        onStrokeDrawn: (List<ThumbnailPoint>) -> Unit,
    ) = drawStrokes(
        drawingState = drawingState,
        viewport = ThumbnailViewportState(),
        canDraw = { true },
        isStylusOnly = isStylusOnly,
        onBlocked = {},
        onStrokeDrawn = onStrokeDrawn,
    )

    private class Pointer(val id: Long, val type: PointerType)

    /**
     * 정해 둔 이벤트를 차례로 내준다. 다 내준 뒤에는 다음 이벤트를 영원히 기다린다 — 제스처가 아직
     * 끝나지 않은 채 손이 머물러 있는 상태다.
     */
    private class PointerScript : AwaitPointerEventScope {
        private val pressed = mutableMapOf<Long, Offset>()
        private val steps = mutableListOf<() -> PointerEvent>()
        private val hooks = mutableMapOf<Int, () -> Unit>()
        private var time = 0L
        private var index = 0

        override var currentEvent: PointerEvent = PointerEvent(emptyList())
        override val size = IntSize(1000, 1000)
        override val density = 1f
        override val fontScale = 1f
        override val viewConfiguration = object : ViewConfiguration {
            override val longPressTimeoutMillis = 500L
            override val doubleTapTimeoutMillis = 300L
            override val doubleTapMinTimeMillis = 40L
            override val touchSlop = 8f
        }

        fun down(pointer: Pointer, at: Offset = Offset.Zero) = step(pointer, position = at, isPressed = true)

        fun move(pointer: Pointer, to: Offset) = step(pointer, position = to, isPressed = true)

        fun up(pointer: Pointer) = step(pointer, position = null, isPressed = false)

        /** 닿지 않은 채 다가온 펜. 이 이벤트에는 얹어 둔 손이 실리지 않는다. */
        fun hover(pointer: Pointer) = apply {
            steps += {
                time++
                PointerEvent(listOf(change(pointer, Offset.Zero, Offset.Zero, isPressed = false, wasPressed = false)))
            }
        }

        /** 다음 이벤트를 내주기 직전에 [block] 을 부른다. */
        fun onNext(block: () -> Unit) = apply { hooks[steps.size] = block }

        fun run(block: suspend AwaitPointerEventScope.() -> Unit) {
            block.startCoroutine(this, Continuation(EmptyCoroutineContext) { it.getOrThrow() })
        }

        private fun step(pointer: Pointer, position: Offset?, isPressed: Boolean) = apply {
            steps += {
                time++
                val previous = pressed[pointer.id]
                if (isPressed) pressed[pointer.id] = position!! else pressed.remove(pointer.id)
                val others = pressed.filterKeys { it != pointer.id }.map { (id, at) ->
                    change(Pointer(id, typeOf(id)), at, at, isPressed = true, wasPressed = true)
                }
                val moved = change(
                    pointer = pointer,
                    position = position ?: previous ?: Offset.Zero,
                    previousPosition = previous ?: position ?: Offset.Zero,
                    isPressed = isPressed,
                    wasPressed = previous != null,
                )
                PointerEvent(others + moved)
            }
        }

        private fun change(pointer: Pointer, position: Offset, previousPosition: Offset, isPressed: Boolean, wasPressed: Boolean) =
            PointerInputChange(
                id = PointerId(pointer.id),
                uptimeMillis = time,
                position = position,
                pressed = isPressed,
                previousUptimeMillis = time - 1,
                previousPosition = previousPosition,
                previousPressed = wasPressed,
                isInitiallyConsumed = false,
                type = pointer.type,
            )

        override suspend fun awaitPointerEvent(pass: PointerEventPass): PointerEvent {
            if (index >= steps.size) return suspendCoroutine { }
            hooks[index]?.invoke()
            currentEvent = steps[index++]()
            return currentEvent
        }
    }

    private companion object {
        val FINGER = Pointer(1, PointerType.Touch)
        val PALM = Pointer(2, PointerType.Touch)
        val STYLUS = Pointer(3, PointerType.Stylus)
        val ERASER = Pointer(4, PointerType.Eraser)

        fun typeOf(id: Long) = listOf(FINGER, PALM, STYLUS, ERASER).first { it.id == id }.type
    }
}
