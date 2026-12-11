package com.kintmin.jellytube.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SequentialWriterTest {

    private val done = mutableListOf<String>()
    private val failures = mutableListOf<Exception>()

    private fun TestScope.runWriter(block: SequentialWriter.() -> Unit) {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        SequentialWriter(scope) { failures += it }.block()
        advanceUntilIdle()
        scope.cancel()
    }

    @Test
    fun `앞의 쓰기가 suspend 해도 뒤의 쓰기는 그 뒤에 끝난다`() = runTest {
        runWriter {
            enqueue { delay(100); done += "복원 행" }
            enqueue { done += "마지막 센서 값" }
        }

        assertEquals(listOf("복원 행", "마지막 센서 값"), done)
    }

    @Test
    fun `쓰기 하나가 던져도 다음 쓰기를 계속한다`() = runTest {
        runWriter {
            enqueue { throw IllegalStateException() }
            enqueue { done += "마지막 센서 값" }
        }

        assertEquals(listOf("마지막 센서 값"), done)
        assertEquals(1, failures.size)
    }
}
