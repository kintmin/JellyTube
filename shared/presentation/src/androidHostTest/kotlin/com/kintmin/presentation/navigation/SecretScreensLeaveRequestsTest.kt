package com.kintmin.presentation.navigation

import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SecretScreensLeaveRequestsTest {

    private val mustLeave = MutableStateFlow(false)
    private val lifecycleState = MutableStateFlow(Lifecycle.State.RESUMED)

    @Test
    fun `가려진 사이에 끝나면 다시 보일 때 걷는다`() = runTest {
        val requests = collectRequests()
        lifecycleState.value = Lifecycle.State.CREATED

        mustLeave.value = true
        assertEquals(0, requests.size)

        lifecycleState.value = Lifecycle.State.STARTED
        assertEquals(1, requests.size)
    }

    @Test
    fun `보이는 채 끝나면 바로 걷는다`() = runTest {
        val requests = collectRequests()

        mustLeave.value = true

        assertEquals(1, requests.size)
    }

    @Test
    fun `다 걷었다고 알리기 전에 다시 가려졌다 보이면 또 걷는다`() = runTest {
        val requests = collectRequests()
        mustLeave.value = true

        lifecycleState.value = Lifecycle.State.CREATED
        lifecycleState.value = Lifecycle.State.STARTED

        assertEquals(2, requests.size)
    }

    @Test
    fun `다 걷은 뒤에는 보였다 가려져도 걷지 않는다`() = runTest {
        val requests = collectRequests()
        mustLeave.value = true
        mustLeave.value = false

        lifecycleState.value = Lifecycle.State.CREATED
        lifecycleState.value = Lifecycle.State.STARTED

        assertEquals(1, requests.size)
    }

    private fun kotlinx.coroutines.test.TestScope.collectRequests(): List<Unit> {
        val requests = mutableListOf<Unit>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            secretScreensLeaveRequests(mustLeave, lifecycleState).collect { requests += it }
        }
        return requests
    }
}
