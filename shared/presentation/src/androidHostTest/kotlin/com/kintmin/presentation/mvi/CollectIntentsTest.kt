package com.kintmin.presentation.mvi

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CollectIntentsTest {

    private data object Delete : ThrottledIntent
    private data object Save : ThrottledIntent
    private data class Pick(val id: Int) : ThrottledIntent

    /** 마커가 없으므로 연타도 지나가야 한다. */
    private data object Drag

    private var now = 1_000L

    /** [steps] 는 emit 사이에 시계를 움직인다. */
    private fun intents(vararg steps: Pair<Any, Long>) = flow {
        steps.forEach { (intent, advance) ->
            emit(intent)
            now += advance
        }
    }

    private suspend fun passed(vararg steps: Pair<Any, Long>): List<Any> =
        intents(*steps).throttled(windowMillis = 200, currentTimeMillis = { now }).toList()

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
        // 50ms 간격으로 네 번 더 눌러도, 처음 통과로부터 200ms 가 되는 것만 지나간다.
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

    @Test
    fun `collectIntents 가 거른 뒤 핸들러로 넘긴다`() = runTest {
        val handled = mutableListOf<Any>()
        val channel = Channel<Any>(Channel.UNLIMITED)
        channel.collectIntents(TestScope(UnconfinedTestDispatcher(testScheduler))) { handled += it }

        // 같은 것을 잇따라 보내면 뒤의 것이 버려지고, 마커 없는 것은 그대로 간다.
        channel.trySend(Delete)
        channel.trySend(Delete)
        channel.trySend(Drag)
        channel.trySend(Drag)

        assertEquals(listOf(Delete, Drag, Drag), handled)
    }
}
