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

    /** 창을 덮는 확장점. 프로덕션은 하나의 창을 쓰지만 거르는 쪽은 마커가 준 값을 본다. */
    private data object LongWindow : ThrottledIntent {
        override val throttleWindow = WINDOW * 2
    }

    /** 키를 덮는 확장점. 값이 달라도 서로를 막아야 하는 이유가 생기면 이렇게 묶는다. */
    private data class SharedKey(val id: Int) : ThrottledIntent {
        override val throttleKey: Any get() = SharedKey::class
        override val throttleWindow = WINDOW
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
    fun `마커가 없는 intent 는 연타도 지나간다`() = runTest {
        assertEquals(listOf(Drag, Drag, Drag), passed(Drag to 0, Drag to 0, Drag to 0))
    }

    /** 키 하나만 기억하므로 사이에 다른 키가 끼면 창이 풀린다. */
    @Test
    fun `사이에 다른 키가 끼면 창이 풀린다`() = runTest {
        val result = passed(Delete to 10, Save to 10, Delete to 0)

        assertEquals(listOf(Delete, Save, Delete), result)
    }

    @Test
    fun `마커가 덮은 창을 쓴다`() = runTest {
        val result = passed(LongWindow to 200, LongWindow to 200, LongWindow to 0)

        assertEquals(listOf(LongWindow, LongWindow), result)
    }

    @Test
    fun `마커가 덮은 키로 묶으면 값이 달라도 막는다`() = runTest {
        assertEquals(listOf(SharedKey(1)), passed(SharedKey(1) to 100, SharedKey(2) to 0))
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
    }
}
