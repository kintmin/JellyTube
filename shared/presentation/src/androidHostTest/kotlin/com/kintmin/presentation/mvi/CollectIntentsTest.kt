package com.kintmin.presentation.mvi

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class CollectIntentsTest {

    // 창은 마커가 정한다. 테스트가 자기 값을 주어 프로덕션 상수와 떨어진다 — 여기서 고정하는
    // 것은 "키와 창을 마커에서 읽는다" 이지 그 숫자가 아니다.
    private data object Delete : ThrottledIntent {
        override val throttleWindow = WINDOW
    }

    private data object Save : ThrottledIntent {
        override val throttleWindow = WINDOW
    }

    private data class Pick(val id: Int) : ThrottledIntent {
        override val throttleWindow = WINDOW
    }

    private data object PlayPause : QueueThrottledIntent {
        override val throttleWindow = QUEUE_WINDOW
    }

    private data class PlayTrack(val id: Int) : QueueThrottledIntent {
        override val throttleWindow = QUEUE_WINDOW
    }

    /** 마커가 없으므로 연타도 지나가야 한다. */
    private data object Drag

    private val timeSource = TestTimeSource()

    /** [steps] 는 emit 사이에 시계를 움직인다. */
    private fun intents(vararg steps: Pair<Any, Long>) = flow {
        steps.forEach { (intent, advance) ->
            emit(intent)
            timeSource += advance.milliseconds
        }
    }

    private suspend fun passed(vararg steps: Pair<Any, Long>): List<Any> =
        intents(*steps).throttled(timeSource).toList()

    @Test
    fun `같은 intent 가 창 안에 다시 오면 버린다`() = runTest {
        assertEquals(listOf(Delete), passed(Delete to 100, Delete to 0))
    }

    @Test
    fun `창이 지나면 다시 통과시킨다`() = runTest {
        assertEquals(listOf(Delete, Delete), passed(Delete to 200, Delete to 0))
    }

    @Test
    fun `누르고 있는 동안에도 창은 밀리지 않는다`() = runTest {
        val result = passed(
            Delete to 50, Delete to 50, Delete to 50, Delete to 50, Delete to 0,
        )

        assertEquals(listOf(Delete, Delete), result)
    }

    @Test
    fun `값이 다른 intent 는 막지 않는다`() = runTest {
        assertEquals(listOf(Pick(1), Pick(2)), passed(Pick(1) to 10, Pick(2) to 0))
    }

    @Test
    fun `서로 다른 intent 를 번갈아 누르면 둘 다 지나간다`() = runTest {
        assertEquals(
            listOf(Delete, Save, Delete),
            passed(Delete to 10, Save to 10, Delete to 0),
        )
    }

    @Test
    fun `마커가 없는 intent 는 연타도 지나간다`() = runTest {
        assertEquals(listOf(Drag, Drag, Drag), passed(Drag to 0, Drag to 0, Drag to 0))
    }

    /** 시계가 뒤로 가도 그 intent 가 영구히 막히지 않는다. */
    @Test
    fun `창이 지난 뒤에는 시계와 무관하게 통과시킨다`() = runTest {
        val first = passed(Delete to 300, Delete to 0)

        assertEquals(listOf(Delete, Delete), first)
    }

    // ── 큐를 건드리는 intent ────────────────────────────────────────────────

    @Test
    fun `큐 intent 는 값이 달라도 서로를 막는다`() = runTest {
        assertEquals(listOf(PlayTrack(1)), passed(PlayTrack(1) to 100, PlayTrack(2) to 0))
    }

    @Test
    fun `큐 intent 는 종류가 달라도 서로를 막는다`() = runTest {
        assertEquals(listOf(PlayPause), passed(PlayPause to 100, PlayTrack(1) to 0))
    }

    @Test
    fun `큐 intent 는 더 긴 창을 쓴다`() = runTest {
        // 생성·파괴 창(200ms)은 지났지만 큐 창(500ms)은 아직이다.
        assertEquals(listOf(PlayPause), passed(PlayPause to 300, PlayPause to 0))
    }

    @Test
    fun `큐 창이 지나면 다시 통과시킨다`() = runTest {
        assertEquals(listOf(PlayPause, PlayPause), passed(PlayPause to 500, PlayPause to 0))
    }

    @Test
    fun `큐 intent 와 그 밖의 intent 는 서로를 막지 않는다`() = runTest {
        assertEquals(
            listOf(PlayPause, Delete, PlayPause),
            passed(PlayPause to 10, Delete to 10, PlayPause to 0),
        )
    }

    @Test
    fun `collectIntents 가 거른 뒤 핸들러로 넘긴다`() = runTest {
        val handled = mutableListOf<Any>()
        val channel = Channel<Any>(Channel.UNLIMITED)
        channel.collectIntents(backgroundScope) { handled += it }
        runCurrent()

        channel.trySend(Delete)
        channel.trySend(Delete)
        channel.trySend(Drag)
        channel.trySend(Drag)
        runCurrent()

        assertEquals(listOf(Delete, Drag, Drag), handled)
    }

    private companion object {
        val WINDOW = 200.milliseconds
        val QUEUE_WINDOW = 500.milliseconds
    }
}
