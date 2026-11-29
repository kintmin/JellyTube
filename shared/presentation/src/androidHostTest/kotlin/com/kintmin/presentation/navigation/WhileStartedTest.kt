package com.kintmin.presentation.navigation

import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WhileStartedTest {

    private val lifecycleState = MutableStateFlow(Lifecycle.State.CREATED)
    private val channel = Channel<Int>(capacity = 8)

    @Test
    fun `가려진 동안 들어온 것은 다시 보일 때 꺼낸다`() = runTest {
        val received = mutableListOf<Int>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            channel.receiveAsFlow().whileStarted(lifecycleState).collect { received += it }
        }

        channel.send(1)
        assertEquals(emptyList<Int>(), received)

        lifecycleState.value = Lifecycle.State.STARTED
        assertEquals(listOf(1), received)
    }

    @Test
    fun `다시 가려지면 그 뒤에 들어온 것은 꺼내지 않는다`() = runTest {
        val received = mutableListOf<Int>()
        lifecycleState.value = Lifecycle.State.RESUMED
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            channel.receiveAsFlow().whileStarted(lifecycleState).collect { received += it }
        }

        channel.send(1)
        lifecycleState.value = Lifecycle.State.CREATED
        channel.send(2)
        assertEquals(listOf(1), received)

        lifecycleState.value = Lifecycle.State.STARTED
        assertEquals(listOf(1, 2), received)
    }
}
